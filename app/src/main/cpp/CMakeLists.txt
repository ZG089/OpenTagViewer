# Native code for this app.
#
# Currently one thing: support for running Apple's ADI (Anisette) libraries in-process, so
# logins do not have to go through somebody else's Anisette server.
#
# Those libraries are Apple's. They are never redistributed by this project - they are fetched
# at runtime from Apple's own CDN, which is the same position every public Anisette server is
# in. Nothing here links against them: they are opened with dlopen() and called through
# resolved function pointers, because their symbol names are obfuscated and change between
# APK builds.

cmake_minimum_required(VERSION 3.22.1)

project("opentagviewer")

add_library(${CMAKE_PROJECT_NAME} SHARED
        adi.cpp)

# dlopen/dlsym are in libc on Android, so there is no libdl to link explicitly.
target_link_libraries(${CMAKE_PROJECT_NAME}
        android
        log)

# --------------------------------------------------------------------------------------------
# Stand-ins for two of Apple's libraries.
#
# libstoreservicescore.so declares DT_NEEDED on libCoreFoundation.so and libmediaplatform.so,
# and those two pull in ICU, curl, libxml2, libdispatch and BlocksRuntime - 20 MB that nothing
# ever references, because libstoreservicescore imports no symbol from any of them.
#
# bionic satisfies DT_NEEDED by SONAME against libraries that are already loaded, and does not
# check who built them. So a few kB of generated stubs carrying the right SONAMEs keep the
# linker happy and make the 20 MB unreachable.
#
# The symbol lists are checked in as text and the C is generated here, so no binary artifact of
# Apple's ever enters the repository.
# --------------------------------------------------------------------------------------------

# Defined in stubs/AppleStubs.cmake, which app/src/test/cpp/ includes too - so the host tests
# build exactly the stubs that ship, rather than a copy of how they are built.
include("${CMAKE_CURRENT_SOURCE_DIR}/stubs/AppleStubs.cmake")

add_apple_stub(CoreFoundation)
add_apple_stub(mediaplatform)

# --------------------------------------------------------------------------------------------
# The emulated Mac.
#
# Since 2026-10-12 Apple gives the Find My token only to a Mac or iPhone identity, and a machine
# provisioned by the Android libraries above cannot present as one. So this runs Apple's *macOS*
# CoreADI instead, under an x86_64 emulator - see macadi/MacAdi.cmake and MacCoreAdi.java.
#
# Its own library, not part of libopentagviewer.so: the emulator is GPL-2.0 and several MB, and
# keeping it separate means it is only loaded when the emulated Mac is actually used.
# --------------------------------------------------------------------------------------------

# QEMU/Unicorn cannot run a 64-bit guest on a 32-bit host: the emulated Mac needs an x86_64
# CoreADI, so armeabi-v7a builds have no libmacadi.so at all. Building it there would fail in the
# Unicorn configure step, and shipping a broken emulator would be worse than admitting it is
# absent. The Java side reports this as an unsupported ABI (AGENTS.md rule 25).
if(NOT ANDROID_ABI STREQUAL "armeabi-v7a")
    include("${CMAKE_CURRENT_SOURCE_DIR}/macadi/MacAdi.cmake")

    add_library(macadi SHARED macadi/jni.cpp)
    target_compile_options(macadi PRIVATE -fexceptions)
    target_link_libraries(macadi PRIVATE macadi_core log)
else()
    message(STATUS "Skipping libmacadi.so: x86_64 emulation needs a 64-bit host")
endif()
