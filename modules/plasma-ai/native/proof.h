#pragma once
#include <string>
// Fixed synthetic prompt only. No caller prompt, tools, networking, or history.
std::string plasma_ai_prove(const std::string & model_path);
