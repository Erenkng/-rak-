package com.eren.cirak.format

/** Uygulamanın tanıdığı Material Symbols adları. Arayüzdeki simge eşlemesiyle birebir aynı olmalı. */
object Simgeler {
    const val VARSAYILAN = "auto_awesome"

    val adlar: Set<String> = linkedSetOf(
        "router", "wifi", "lan", "dns", "public", "language", "cable", "hub", "device_hub",
        "network_check", "settings_ethernet", "computer", "desktop_windows", "laptop",
        "phone_android", "smartphone", "devices", "keyboard", "mouse", "monitor", "print",
        "memory", "storage", "save", "folder", "cloud", "backup", "terminal", "code",
        "security", "shield", "lock", "key", "vpn_key", "password", "admin_panel_settings",
        "person", "group", "badge", "support_agent", "headset_mic", "chat", "mail", "call",
        "build", "construction", "handyman", "bug_report", "settings", "tune", "update",
        "download", "apps", "battery_full", "power_settings_new", "restart_alt", "speed",
        "search", "description", "checklist", "school", "lightbulb", "psychology", "quiz",
        "explore", "home", "work", "fingerprint", "bluetooth", "usb", "history", "schedule",
        "confirmation_number", "task_alt", "verified_user", "info", VARSAYILAN,
    )
}
