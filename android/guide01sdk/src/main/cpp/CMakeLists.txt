cmake_minimum_required(VERSION 3.22.1)
project("guide01sdk")

# libguide01_protocol (プリビルド C ライブラリ)
add_library(guide01_protocol SHARED IMPORTED)
set_target_properties(guide01_protocol PROPERTIES
    IMPORTED_LOCATION
    ${CMAKE_SOURCE_DIR}/../../../../../libs/android/${ANDROID_ABI}/libguide01_protocol.so
)

# JNI ラッパー
add_library(guide01sdk SHARED guide01sdk_jni.c)

target_include_directories(guide01sdk PRIVATE
    ${CMAKE_SOURCE_DIR}/../../../../../libs/include
)

target_link_libraries(guide01sdk
    guide01_protocol
    android
    log
)

# Android 16KB ページアライメント対応
target_link_options(guide01sdk PRIVATE -Wl,-z,max-page-size=16384)
