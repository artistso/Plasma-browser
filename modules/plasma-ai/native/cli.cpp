#include "proof.h"
#include <exception>
#include <iostream>
int main(int argc, char ** argv) {
    // The CI caller verifies the exact public model digest before invoking.
    if (argc != 2) return 64;
    try {
        std::cout << plasma_ai_prove(argv[1]) << '\n';
        return 0;
    } catch (const std::exception &) {
        std::cerr << "ERROR local inference failed\n";
        return 1;
    }
}
