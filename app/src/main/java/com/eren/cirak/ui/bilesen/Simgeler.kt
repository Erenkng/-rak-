package com.eren.cirak.ui.bilesen

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.graphics.vector.ImageVector

/** Paketteki Material Symbols adını simgeye çevirir. Liste [com.eren.cirak.format.Simgeler] ile aynıdır. */
fun simgeVektoru(ad: String?): ImageVector = when (ad) {
    "router" -> Icons.Outlined.Router
    "wifi" -> Icons.Outlined.Wifi
    "lan" -> Icons.Outlined.Lan
    "dns" -> Icons.Outlined.Dns
    "public" -> Icons.Outlined.Public
    "language" -> Icons.Outlined.Language
    "cable" -> Icons.Outlined.Cable
    "hub" -> Icons.Outlined.Hub
    "device_hub" -> Icons.Outlined.DeviceHub
    "network_check" -> Icons.Outlined.NetworkCheck
    "settings_ethernet" -> Icons.Outlined.SettingsEthernet
    "computer" -> Icons.Outlined.Computer
    "desktop_windows" -> Icons.Outlined.DesktopWindows
    "laptop" -> Icons.Outlined.Laptop
    "phone_android" -> Icons.Outlined.PhoneAndroid
    "smartphone" -> Icons.Outlined.Smartphone
    "devices" -> Icons.Outlined.Devices
    "keyboard" -> Icons.Outlined.Keyboard
    "mouse" -> Icons.Outlined.Mouse
    "monitor" -> Icons.Outlined.Monitor
    "print" -> Icons.Outlined.Print
    "memory" -> Icons.Outlined.Memory
    "storage" -> Icons.Outlined.Storage
    "save" -> Icons.Outlined.Save
    "folder" -> Icons.Outlined.Folder
    "cloud" -> Icons.Outlined.Cloud
    "backup" -> Icons.Outlined.Backup
    "terminal" -> Icons.Outlined.Terminal
    "code" -> Icons.Outlined.Code
    "security" -> Icons.Outlined.Security
    "shield" -> Icons.Outlined.Shield
    "lock" -> Icons.Outlined.Lock
    "key" -> Icons.Outlined.Key
    "vpn_key" -> Icons.Outlined.VpnKey
    "password" -> Icons.Outlined.Password
    "admin_panel_settings" -> Icons.Outlined.AdminPanelSettings
    "person" -> Icons.Outlined.Person
    "group" -> Icons.Outlined.Group
    "badge" -> Icons.Outlined.Badge
    "support_agent" -> Icons.Outlined.SupportAgent
    "headset_mic" -> Icons.Outlined.HeadsetMic
    "chat" -> Icons.AutoMirrored.Outlined.Chat
    "mail" -> Icons.Outlined.Mail
    "call" -> Icons.Outlined.Call
    "build" -> Icons.Outlined.Build
    "construction" -> Icons.Outlined.Construction
    "handyman" -> Icons.Outlined.Handyman
    "bug_report" -> Icons.Outlined.BugReport
    "settings" -> Icons.Outlined.Settings
    "tune" -> Icons.Outlined.Tune
    "update" -> Icons.Outlined.Update
    "download" -> Icons.Outlined.Download
    "apps" -> Icons.Outlined.Apps
    "battery_full" -> Icons.Outlined.BatteryFull
    "power_settings_new" -> Icons.Outlined.PowerSettingsNew
    "restart_alt" -> Icons.Outlined.RestartAlt
    "speed" -> Icons.Outlined.Speed
    "search" -> Icons.Outlined.Search
    "description" -> Icons.Outlined.Description
    "checklist" -> Icons.Outlined.Checklist
    "school" -> Icons.Outlined.School
    "lightbulb" -> Icons.Outlined.Lightbulb
    "psychology" -> Icons.Outlined.Psychology
    "quiz" -> Icons.Outlined.Quiz
    "explore" -> Icons.Outlined.Explore
    "home" -> Icons.Outlined.Home
    "work" -> Icons.Outlined.Work
    "fingerprint" -> Icons.Outlined.Fingerprint
    "bluetooth" -> Icons.Outlined.Bluetooth
    "usb" -> Icons.Outlined.Usb
    "history" -> Icons.Outlined.History
    "schedule" -> Icons.Outlined.Schedule
    "confirmation_number" -> Icons.Outlined.ConfirmationNumber
    "task_alt" -> Icons.Outlined.TaskAlt
    "verified_user" -> Icons.Outlined.VerifiedUser
    "info" -> Icons.Outlined.Info
    else -> Icons.Outlined.AutoAwesome
}
