cmake_minimum_required(VERSION 3.22.1)
project(hydronengine C)
add_library(hydronengine SHARED engine.c)
target_link_libraries(hydronengine dl log)
