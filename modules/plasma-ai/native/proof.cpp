#include "proof.h"
#include "llama.h"
#include <algorithm>
#include <chrono>
#include <memory>
#include <mutex>
#include <stdexcept>
#include <thread>
#include <vector>

namespace {
using Clock = std::chrono::steady_clock;
void quiet(ggml_log_level, const char *, void *) {}
bool timed_out(void * data) {
    return Clock::now() >= *static_cast<Clock::time_point *>(data);
}
std::mutex inference_mutex;
std::once_flag backend_initialized;
}  // namespace

std::string plasma_ai_prove(const std::string & model_path) {
    // Serialized model/context lifecycle; no retained prompt, model, or KV cache.
    std::lock_guard<std::mutex> guard(inference_mutex);
    std::call_once(backend_initialized, [] {
        llama_log_set(quiet, nullptr);
        llama_backend_init();
    });
    const auto start = Clock::now();
    auto mp = llama_model_default_params();
    mp.n_gpu_layers = 0;
    mp.use_mmap = true;
    using Model = std::unique_ptr<llama_model, decltype(&llama_model_free)>;
    Model model(llama_model_load_from_file(model_path.c_str(), mp), llama_model_free);
    if (!model) throw std::runtime_error("Pinned model could not load");
    const auto * vocab = llama_model_get_vocab(model.get());
    if (!vocab) throw std::runtime_error("Missing model vocabulary");

    // Qwen2.5-Coder Instruct ChatML, deliberately synthetic and reproducible.
    const std::string prompt =
        "<|im_start|>system\nYou are a local coding assistant. Answer briefly.<|im_end|>\n"
        "<|im_start|>user\nWhat is 2 + 2? Reply only with the number.<|im_end|>\n"
        "<|im_start|>assistant\n";
    std::vector<llama_token> tokens(128);
    int count = llama_tokenize(vocab, prompt.data(), static_cast<int32_t>(prompt.size()),
                               tokens.data(), static_cast<int32_t>(tokens.size()), true, true);
    if (count <= 0 || count > 128) throw std::runtime_error("Synthetic prompt tokenization failed");
    tokens.resize(count);

    auto cp = llama_context_default_params();
    cp.n_ctx = 256;
    cp.n_batch = 128;
    cp.n_ubatch = 128;
    const auto threads = std::max(1u, std::min(4u, std::thread::hardware_concurrency()));
    cp.n_threads = static_cast<int32_t>(threads);
    cp.n_threads_batch = static_cast<int32_t>(threads);
    // Set deadline before context creation; llama's abort callback bounds decode,
    // not model loading. Physical device thermal and loading behavior remain to test.
    auto deadline = Clock::now() + std::chrono::seconds(90);
    cp.abort_callback = timed_out;
    cp.abort_callback_data = &deadline;
    using Context = std::unique_ptr<llama_context, decltype(&llama_free)>;
    Context ctx(llama_init_from_model(model.get(), cp), llama_free);
    if (!ctx) throw std::runtime_error("Context creation failed");
    using Sampler = std::unique_ptr<llama_sampler, decltype(&llama_sampler_free)>;
    Sampler sampler(llama_sampler_init_greedy(), llama_sampler_free);
    if (!sampler) throw std::runtime_error("Sampler creation failed");

    llama_batch batch = llama_batch_get_one(tokens.data(), static_cast<int32_t>(tokens.size()));
    std::string output;
    int generated = 0;
    llama_token next = LLAMA_TOKEN_NULL;
    for (int i = 0; i < 16; ++i) {
        if (timed_out(&deadline) || llama_decode(ctx.get(), batch) != 0)
            throw std::runtime_error("Synthetic decode failed or expired");
        next = llama_sampler_sample(sampler.get(), ctx.get(), -1);
        if (llama_vocab_is_eog(vocab, next)) break;
        char piece[256];
        const int n = llama_token_to_piece(vocab, next, piece, sizeof(piece), 0, false);
        if (n < 0 || n > static_cast<int>(sizeof(piece)))
            throw std::runtime_error("Token conversion failed");
        output.append(piece, static_cast<size_t>(n));
        ++generated;
        batch = llama_batch_get_one(&next, 1);
    }
    if (generated == 0 || output.empty()) throw std::runtime_error("Model generated no text");
    const auto millis = std::chrono::duration_cast<std::chrono::milliseconds>(Clock::now() - start).count();
    return "OK tokens=" + std::to_string(generated) + " elapsed_ms=" + std::to_string(millis) + "\n" + output;
}
