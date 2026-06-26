cmake_minimum_required(VERSION 3.10)
project(ServidorCpp)

# Ajustar estándar de C++
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# Buscar las librerías de red de Windows (ws2_32)
find_package(Threads REQUIRED)

# Definir el ejecutable
add_executable(ServidorCpp main.cpp)

# Vincular librerías de red
target_link_libraries(ServidorCpp PRIVATE Threads::Threads ws2_32)