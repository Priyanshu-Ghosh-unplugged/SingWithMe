package com.example.singwithme

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform