package com.example.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

enum class ToolCategory(val id: String, val defaultTitle: String) {
    CALCULATOR("calculator", "Advanced Calculator"),
    FINANCIAL("financial", "Financial Calculators (1–25)"),
    UNIT_CONVERTERS("units", "Unit Converters (26–40)"),
    DATE_TIME("datetime", "Date & Time Tools (41–54)"),
    TEXT_DOCS("textdocs", "Text & Document Tools (55–70)"),
    CONTACTS("contacts", "Contact Manager (71–85)"),
    FILE_MANAGER("files", "File Manager (86–105)"),
    ORGANIZER("organizer", "Personal Organizer (106–123)"),
    FINANCE_MGR("financemgr", "Personal Finance (124–140)"),
    EMERGENCY("emergency", "Emergency & Safety (141–149)"),
    UTILITIES("utilities", "Utility Tools (150–170)"),
    VAULTS("vaults", "Personal Wallet (5 Secure Vaults)")
}

data class ToolDefinition(
    val id: Int,
    val title: String,
    val category: ToolCategory,
    val icon: ImageVector,
    val keywords: String = "",
    val moduleLockKey: String? = null
)

object ToolRegistry {
    val allTools: List<ToolDefinition> = listOf(
        ToolDefinition(0, "Advanced Calculator", ToolCategory.CALCULATOR, Icons.Filled.Calculate, "math scientific percentage factorial sqrt"),
        // 1 - 25 Financial Calculators
        ToolDefinition(1, "Percentage Calculator", ToolCategory.FINANCIAL, Icons.Filled.Percent, "percent ratio"),
        ToolDefinition(2, "Percentage Increase", ToolCategory.FINANCIAL, Icons.Filled.TrendingUp, "growth increase percent"),
        ToolDefinition(3, "Percentage Decrease", ToolCategory.FINANCIAL, Icons.Filled.TrendingDown, "drop decrease percent"),
        ToolDefinition(4, "Percentage Difference", ToolCategory.FINANCIAL, Icons.AutoMirrored.Filled.CompareArrows, "difference compare percent"),
        ToolDefinition(5, "Reverse Percentage", ToolCategory.FINANCIAL, Icons.Filled.Replay, "original price reverse percent"),
        ToolDefinition(6, "Discount Calculator", ToolCategory.FINANCIAL, Icons.Filled.LocalOffer, "sale discount off"),
        ToolDefinition(7, "GST Calculator", ToolCategory.FINANCIAL, Icons.Filled.Receipt, "tax gst india"),
        ToolDefinition(8, "GST Inclusive Calculator", ToolCategory.FINANCIAL, Icons.Filled.ReceiptLong, "gst inclusive tax"),
        ToolDefinition(9, "GST Exclusive Calculator", ToolCategory.FINANCIAL, Icons.Filled.RequestQuote, "gst exclusive tax"),
        ToolDefinition(10, "Profit Calculator", ToolCategory.FINANCIAL, Icons.Filled.AttachMoney, "profit gain"),
        ToolDefinition(11, "Loss Calculator", ToolCategory.FINANCIAL, Icons.Filled.MoneyOff, "loss"),
        ToolDefinition(12, "Profit Margin Calculator", ToolCategory.FINANCIAL, Icons.Filled.PieChart, "margin revenue"),
        ToolDefinition(13, "Markup Calculator", ToolCategory.FINANCIAL, Icons.Filled.Addchart, "markup cost"),
        ToolDefinition(14, "Simple Interest Calculator", ToolCategory.FINANCIAL, Icons.Filled.Savings, "simple interest si"),
        ToolDefinition(15, "Compound Interest Calculator", ToolCategory.FINANCIAL, Icons.Filled.AccountBalance, "compound interest ci"),
        ToolDefinition(16, "EMI Calculator", ToolCategory.FINANCIAL, Icons.Filled.CreditCard, "emi loan monthly"),
        ToolDefinition(17, "Loan Interest Calculator", ToolCategory.FINANCIAL, Icons.Filled.Payments, "loan interest"),
        ToolDefinition(18, "Monthly Savings Calculator", ToolCategory.FINANCIAL, Icons.Filled.Savings, "monthly savings"),
        ToolDefinition(19, "Annual Savings Calculator", ToolCategory.FINANCIAL, Icons.Filled.AccountBalanceWallet, "annual yearly savings"),
        ToolDefinition(20, "Investment Return Calculator", ToolCategory.FINANCIAL, Icons.Filled.ShowChart, "roi investment return"),
        ToolDefinition(21, "Commission Calculator", ToolCategory.FINANCIAL, Icons.Filled.Handshake, "commission sales"),
        ToolDefinition(22, "Salary Calculator", ToolCategory.FINANCIAL, Icons.Filled.Badge, "salary ctc monthly annual"),
        ToolDefinition(23, "Tax Estimation Calculator", ToolCategory.FINANCIAL, Icons.Filled.Assessment, "income tax slab estimate"),
        ToolDefinition(24, "Bill Splitting Calculator", ToolCategory.FINANCIAL, Icons.Filled.Group, "split bill tip"),
        ToolDefinition(25, "Currency Converter", ToolCategory.FINANCIAL, Icons.Filled.CurrencyExchange, "currency forex usd inr eur exchange rate"),
        // 26 - 40 Unit Converters
        ToolDefinition(26, "Length Converter", ToolCategory.UNIT_CONVERTERS, Icons.Filled.Straighten, "meter cm mm inch foot yard"),
        ToolDefinition(27, "Weight Converter", ToolCategory.UNIT_CONVERTERS, Icons.Filled.FitnessCenter, "kg gram pound ounce ton"),
        ToolDefinition(28, "Temperature Converter", ToolCategory.UNIT_CONVERTERS, Icons.Filled.Thermostat, "celsius fahrenheit kelvin"),
        ToolDefinition(29, "Area Converter", ToolCategory.UNIT_CONVERTERS, Icons.Filled.SquareFoot, "sqft acre hectare sqm"),
        ToolDefinition(30, "Volume Converter", ToolCategory.UNIT_CONVERTERS, Icons.Filled.LocalDrink, "liter ml gallon cup"),
        ToolDefinition(31, "Speed Converter", ToolCategory.UNIT_CONVERTERS, Icons.Filled.Speed, "kmh mph mps knot"),
        ToolDefinition(32, "Time Converter", ToolCategory.UNIT_CONVERTERS, Icons.Filled.Schedule, "second minute hour day week"),
        ToolDefinition(33, "Data Storage Converter", ToolCategory.UNIT_CONVERTERS, Icons.Filled.Storage, "kb mb gb tb byte bit"),
        ToolDefinition(34, "Distance Converter", ToolCategory.UNIT_CONVERTERS, Icons.Filled.Route, "km mile nautical lightyear"),
        ToolDefinition(35, "Fuel Efficiency Converter", ToolCategory.UNIT_CONVERTERS, Icons.Filled.LocalGasStation, "kmpl mpg l100km"),
        ToolDefinition(36, "Pressure Converter", ToolCategory.UNIT_CONVERTERS, Icons.Filled.Compress, "pascal bar psi atm"),
        ToolDefinition(37, "Energy Converter", ToolCategory.UNIT_CONVERTERS, Icons.Filled.Bolt, "joule calorie kwh btu"),
        ToolDefinition(38, "Power Converter", ToolCategory.UNIT_CONVERTERS, Icons.Filled.ElectricalServices, "watt kw hp"),
        ToolDefinition(39, "Angle Converter", ToolCategory.UNIT_CONVERTERS, Icons.Filled.ChangeHistory, "degree radian gradian"),
        ToolDefinition(40, "Number Systems Converter", ToolCategory.UNIT_CONVERTERS, Icons.Filled.Code, "binary octal decimal hex"),
        // 41 - 54 Date & Time Tools
        ToolDefinition(41, "Age Calculator", ToolCategory.DATE_TIME, Icons.Filled.Cake, "age birthday years months"),
        ToolDefinition(42, "Date Difference", ToolCategory.DATE_TIME, Icons.Filled.DateRange, "date diff interval"),
        ToolDefinition(43, "Days Between Dates", ToolCategory.DATE_TIME, Icons.Filled.CalendarToday, "days count between"),
        ToolDefinition(44, "Working Days Calculator", ToolCategory.DATE_TIME, Icons.Filled.WorkHistory, "business working days"),
        ToolDefinition(45, "Birthday Countdown", ToolCategory.DATE_TIME, Icons.Filled.Celebration, "birthday days left"),
        ToolDefinition(46, "Event Countdown", ToolCategory.DATE_TIME, Icons.Filled.Event, "event countdown"),
        ToolDefinition(47, "Time Duration Calculator", ToolCategory.DATE_TIME, Icons.Filled.Timelapse, "hours minutes duration"),
        ToolDefinition(48, "Time Zone Converter", ToolCategory.DATE_TIME, Icons.Filled.Public, "timezone utc ist est gmt"),
        ToolDefinition(49, "Calendar", ToolCategory.DATE_TIME, Icons.Filled.CalendarMonth, "month calendar schedule"),
        ToolDefinition(50, "World Clock", ToolCategory.DATE_TIME, Icons.Filled.Language, "world clock cities"),
        ToolDefinition(51, "Stopwatch", ToolCategory.DATE_TIME, Icons.Filled.Timer, "stopwatch lap"),
        ToolDefinition(52, "Timer", ToolCategory.DATE_TIME, Icons.Filled.HourglassBottom, "countdown timer alarm"),
        ToolDefinition(53, "Alarm Management", ToolCategory.DATE_TIME, Icons.Filled.Alarm, "alarm wake schedule"),
        ToolDefinition(54, "Recurring Reminders", ToolCategory.DATE_TIME, Icons.Filled.NotificationsActive, "recurring repeat reminder"),
        // 55 - 70 Text & Document Tools
        ToolDefinition(55, "Word Counter", ToolCategory.TEXT_DOCS, Icons.Filled.FormatListNumbered, "words count text"),
        ToolDefinition(56, "Character Counter", ToolCategory.TEXT_DOCS, Icons.Filled.Abc, "characters length"),
        ToolDefinition(57, "Sentence Counter", ToolCategory.TEXT_DOCS, Icons.Filled.ShortText, "sentences"),
        ToolDefinition(58, "Paragraph Counter", ToolCategory.TEXT_DOCS, Icons.Filled.Subject, "paragraphs"),
        ToolDefinition(59, "Uppercase Converter", ToolCategory.TEXT_DOCS, Icons.Filled.TextFields, "uppercase caps"),
        ToolDefinition(60, "Lowercase Converter", ToolCategory.TEXT_DOCS, Icons.Filled.TextFormat, "lowercase"),
        ToolDefinition(61, "Text Cleaner", ToolCategory.TEXT_DOCS, Icons.Filled.CleaningServices, "clean spaces trim"),
        ToolDefinition(62, "Duplicate Line Remover", ToolCategory.TEXT_DOCS, Icons.Filled.FilterNone, "unique deduplicate lines"),
        ToolDefinition(63, "Text Sorter", ToolCategory.TEXT_DOCS, Icons.AutoMirrored.Filled.Sort, "sort lines alphabetical"),
        ToolDefinition(64, "Text Comparison", ToolCategory.TEXT_DOCS, Icons.Filled.Difference, "compare diff text"),
        ToolDefinition(65, "Secure Text Storage", ToolCategory.TEXT_DOCS, Icons.Filled.EnhancedEncryption, "encrypted secret text", moduleLockKey = "NOTES"),
        ToolDefinition(66, "QR Code Generator", ToolCategory.TEXT_DOCS, Icons.Filled.QrCode2, "generate qr code"),
        ToolDefinition(67, "QR Code Scanner", ToolCategory.TEXT_DOCS, Icons.Filled.QrCodeScanner, "scan qr camera"),
        ToolDefinition(68, "Barcode Scanner", ToolCategory.TEXT_DOCS, Icons.Filled.DocumentScanner, "scan barcode camera"),
        ToolDefinition(69, "Password Generator", ToolCategory.TEXT_DOCS, Icons.Filled.Key, "random password"),
        ToolDefinition(70, "Password Strength Checker", ToolCategory.TEXT_DOCS, Icons.Filled.Security, "entropy password check"),
        // 71 - 85 Contact Manager
        ToolDefinition(71, "Create Contacts", ToolCategory.CONTACTS, Icons.Filled.PersonAdd, "add contact"),
        ToolDefinition(72, "Edit Contacts", ToolCategory.CONTACTS, Icons.Filled.Edit, "edit contact"),
        ToolDefinition(73, "Delete Contacts", ToolCategory.CONTACTS, Icons.Filled.PersonRemove, "delete contact"),
        ToolDefinition(74, "Import Contacts", ToolCategory.CONTACTS, Icons.Filled.ContactPhone, "import device contacts"),
        ToolDefinition(75, "Export Contacts", ToolCategory.CONTACTS, Icons.Filled.FileUpload, "export contacts"),
        ToolDefinition(76, "Contact Groups", ToolCategory.CONTACTS, Icons.Filled.Groups, "groups family ministry"),
        ToolDefinition(77, "Favorite Contacts", ToolCategory.CONTACTS, Icons.Filled.Star, "favorite contacts"),
        ToolDefinition(78, "Contact Search", ToolCategory.CONTACTS, Icons.Filled.Search, "find contact"),
        ToolDefinition(79, "Duplicate Contact Detection", ToolCategory.CONTACTS, Icons.Filled.FindReplace, "duplicate merge"),
        ToolDefinition(80, "Contact Backup", ToolCategory.CONTACTS, Icons.Filled.Backup, "backup contacts"),
        ToolDefinition(81, "Contact Restore", ToolCategory.CONTACTS, Icons.Filled.Restore, "restore contacts"),
        ToolDefinition(82, "Contact Sharing", ToolCategory.CONTACTS, Icons.Filled.Share, "share contact"),
        ToolDefinition(83, "Contact Notes", ToolCategory.CONTACTS, Icons.Filled.Note, "contact note"),
        ToolDefinition(84, "Emergency Contacts", ToolCategory.CONTACTS, Icons.Filled.Emergency, "emergency contact"),
        ToolDefinition(85, "VCF Import & Export", ToolCategory.CONTACTS, Icons.Filled.ContactPage, "vcard vcf"),
        // 86 - 105 File Manager
        ToolDefinition(86, "Create Folders", ToolCategory.FILE_MANAGER, Icons.Filled.CreateNewFolder, "new folder", moduleLockKey = "PERSONAL_DOCS"),
        ToolDefinition(87, "Rename Files", ToolCategory.FILE_MANAGER, Icons.Filled.DriveFileRenameOutline, "rename file", moduleLockKey = "PERSONAL_DOCS"),
        ToolDefinition(88, "Move Files", ToolCategory.FILE_MANAGER, Icons.Filled.DriveFileMove, "move file", moduleLockKey = "PERSONAL_DOCS"),
        ToolDefinition(89, "Copy Files", ToolCategory.FILE_MANAGER, Icons.Filled.FileCopy, "copy file", moduleLockKey = "PERSONAL_DOCS"),
        ToolDefinition(90, "Delete Files", ToolCategory.FILE_MANAGER, Icons.Filled.Delete, "delete file", moduleLockKey = "PERSONAL_DOCS"),
        ToolDefinition(91, "Search Files", ToolCategory.FILE_MANAGER, Icons.Filled.ManageSearch, "search files", moduleLockKey = "PERSONAL_DOCS"),
        ToolDefinition(92, "Sort Files", ToolCategory.FILE_MANAGER, Icons.AutoMirrored.Filled.Sort, "sort files", moduleLockKey = "PERSONAL_DOCS"),
        ToolDefinition(93, "Filter Files", ToolCategory.FILE_MANAGER, Icons.Filled.FilterList, "filter files", moduleLockKey = "PERSONAL_DOCS"),
        ToolDefinition(94, "Image Viewer", ToolCategory.FILE_MANAGER, Icons.Filled.Image, "view image photo", moduleLockKey = "PERSONAL_DOCS"),
        ToolDefinition(95, "PDF Viewer", ToolCategory.FILE_MANAGER, Icons.Filled.PictureAsPdf, "read pdf document", moduleLockKey = "PERSONAL_DOCS"),
        ToolDefinition(96, "Document Organization", ToolCategory.FILE_MANAGER, Icons.Filled.FolderSpecial, "organize documents", moduleLockKey = "PERSONAL_DOCS"),
        ToolDefinition(97, "Favorite Files", ToolCategory.FILE_MANAGER, Icons.Filled.Star, "starred files", moduleLockKey = "PERSONAL_DOCS"),
        ToolDefinition(98, "Recent Files", ToolCategory.FILE_MANAGER, Icons.Filled.History, "recent files", moduleLockKey = "PERSONAL_DOCS"),
        ToolDefinition(99, "File Information", ToolCategory.FILE_MANAGER, Icons.Filled.Info, "file details metadata", moduleLockKey = "PERSONAL_DOCS"),
        ToolDefinition(100, "File Sharing", ToolCategory.FILE_MANAGER, Icons.Filled.Share, "share file", moduleLockKey = "PERSONAL_DOCS"),
        ToolDefinition(101, "Storage Analysis", ToolCategory.FILE_MANAGER, Icons.Filled.DataUsage, "storage breakdown", moduleLockKey = "PERSONAL_DOCS"),
        ToolDefinition(102, "Private Folder", ToolCategory.FILE_MANAGER, Icons.Filled.FolderZip, "private locked folder", moduleLockKey = "PERSONAL_DOCS"),
        ToolDefinition(103, "Backup Files", ToolCategory.FILE_MANAGER, Icons.Filled.CloudUpload, "backup files", moduleLockKey = "PERSONAL_DOCS"),
        ToolDefinition(104, "Restore Files", ToolCategory.FILE_MANAGER, Icons.Filled.CloudDownload, "restore files", moduleLockKey = "PERSONAL_DOCS"),
        ToolDefinition(105, "Contact File Management", ToolCategory.FILE_MANAGER, Icons.Filled.Contacts, "vcf files", moduleLockKey = "PERSONAL_DOCS"),
        // 106 - 123 Personal Organizer
        ToolDefinition(106, "To-Do List", ToolCategory.ORGANIZER, Icons.Filled.CheckCircle, "todo tasks"),
        ToolDefinition(107, "Daily Planner", ToolCategory.ORGANIZER, Icons.Filled.Today, "daily schedule"),
        ToolDefinition(108, "Weekly Planner", ToolCategory.ORGANIZER, Icons.Filled.ViewWeek, "weekly schedule"),
        ToolDefinition(109, "Monthly Planner", ToolCategory.ORGANIZER, Icons.Filled.CalendarViewMonth, "monthly schedule"),
        ToolDefinition(110, "Personal Diary", ToolCategory.ORGANIZER, Icons.Filled.Book, "diary journal", moduleLockKey = "NOTES"),
        ToolDefinition(111, "Notes Manager", ToolCategory.ORGANIZER, Icons.AutoMirrored.Filled.ListAlt, "notes", moduleLockKey = "NOTES"),
        ToolDefinition(112, "Voice Notes", ToolCategory.ORGANIZER, Icons.Filled.Mic, "audio voice memo", moduleLockKey = "NOTES"),
        ToolDefinition(113, "Shopping List", ToolCategory.ORGANIZER, Icons.Filled.ShoppingBag, "shopping list"),
        ToolDefinition(114, "Grocery List", ToolCategory.ORGANIZER, Icons.Filled.ShoppingCart, "grocery items"),
        ToolDefinition(115, "Habit Tracker", ToolCategory.ORGANIZER, Icons.Filled.Loop, "habits streak"),
        ToolDefinition(116, "Goal Tracker", ToolCategory.ORGANIZER, Icons.Filled.Flag, "goals milestones"),
        ToolDefinition(117, "Birthday Reminders", ToolCategory.ORGANIZER, Icons.Filled.Cake, "birthday reminder"),
        ToolDefinition(118, "Anniversary Reminders", ToolCategory.ORGANIZER, Icons.Filled.Favorite, "anniversary reminder"),
        ToolDefinition(119, "Medication Reminders", ToolCategory.ORGANIZER, Icons.Filled.Medication, "medicine pills"),
        ToolDefinition(120, "Custom Reminders", ToolCategory.ORGANIZER, Icons.Filled.Notifications, "custom reminder"),
        ToolDefinition(121, "Priority Tasks", ToolCategory.ORGANIZER, Icons.Filled.PriorityHigh, "high priority tasks"),
        ToolDefinition(122, "Recurring Tasks", ToolCategory.ORGANIZER, Icons.Filled.Repeat, "recurring tasks"),
        ToolDefinition(123, "Completed Task History", ToolCategory.ORGANIZER, Icons.Filled.TaskAlt, "done tasks history"),
        // 124 - 140 Personal Finance Manager
        ToolDefinition(124, "Income Manager", ToolCategory.FINANCE_MGR, Icons.Filled.AddCard, "income earnings", moduleLockKey = "FINANCE"),
        ToolDefinition(125, "Expense Manager", ToolCategory.FINANCE_MGR, Icons.Filled.ShoppingBasket, "expense spending", moduleLockKey = "FINANCE"),
        ToolDefinition(126, "Cash Balance", ToolCategory.FINANCE_MGR, Icons.Filled.Money, "cash wallet", moduleLockKey = "FINANCE"),
        ToolDefinition(127, "Bank Account Tracking", ToolCategory.FINANCE_MGR, Icons.Filled.AccountBalance, "bank manual balance", moduleLockKey = "FINANCE"),
        ToolDefinition(128, "Manual UPI Records", ToolCategory.FINANCE_MGR, Icons.Filled.QrCode, "upi manual record", moduleLockKey = "FINANCE"),
        ToolDefinition(129, "Credit Tracking", ToolCategory.FINANCE_MGR, Icons.Filled.CreditScore, "credit record", moduleLockKey = "FINANCE"),
        ToolDefinition(130, "Debit Tracking", ToolCategory.FINANCE_MGR, Icons.Filled.CreditCard, "debit record", moduleLockKey = "FINANCE"),
        ToolDefinition(131, "Debt Manager", ToolCategory.FINANCE_MGR, Icons.Filled.Balance, "debt owe", moduleLockKey = "FINANCE"),
        ToolDefinition(132, "Lending Records", ToolCategory.FINANCE_MGR, Icons.Filled.Outbound, "lent money", moduleLockKey = "FINANCE"),
        ToolDefinition(133, "Borrowing Records", ToolCategory.FINANCE_MGR, Icons.Filled.MoveToInbox, "borrowed money", moduleLockKey = "FINANCE"),
        ToolDefinition(134, "Monthly Budget", ToolCategory.FINANCE_MGR, Icons.Filled.PieChart, "monthly budget", moduleLockKey = "FINANCE"),
        ToolDefinition(135, "Category Budgets", ToolCategory.FINANCE_MGR, Icons.Filled.Category, "category limits", moduleLockKey = "FINANCE"),
        ToolDefinition(136, "Savings Goals", ToolCategory.FINANCE_MGR, Icons.Filled.Savings, "savings target", moduleLockKey = "FINANCE"),
        ToolDefinition(137, "Financial Reports", ToolCategory.FINANCE_MGR, Icons.Filled.BarChart, "charts reports", moduleLockKey = "FINANCE"),
        ToolDefinition(138, "Transaction Search", ToolCategory.FINANCE_MGR, Icons.Filled.Search, "search transactions", moduleLockKey = "FINANCE"),
        ToolDefinition(139, "CSV Export", ToolCategory.FINANCE_MGR, Icons.Filled.TableChart, "export csv", moduleLockKey = "FINANCE"),
        ToolDefinition(140, "PDF Reports", ToolCategory.FINANCE_MGR, Icons.Filled.PictureAsPdf, "export pdf statement", moduleLockKey = "FINANCE"),
        // 141 - 149 Emergency & Safety Tools
        ToolDefinition(141, "Emergency Info Card", ToolCategory.EMERGENCY, Icons.Filled.MedicalInformation, "emergency card"),
        ToolDefinition(142, "Emergency Contact List", ToolCategory.EMERGENCY, Icons.Filled.ContactEmergency, "sos contacts"),
        ToolDefinition(143, "Medical Information", ToolCategory.EMERGENCY, Icons.Filled.LocalHospital, "allergies medical"),
        ToolDefinition(144, "Blood Group Field", ToolCategory.EMERGENCY, Icons.Filled.Bloodtype, "blood group"),
        ToolDefinition(145, "Family Information", ToolCategory.EMERGENCY, Icons.Filled.FamilyRestroom, "family info"),
        ToolDefinition(146, "Emergency Checklist", ToolCategory.EMERGENCY, Icons.Filled.Checklist, "emergency kit checklist"),
        ToolDefinition(147, "Location Sharing", ToolCategory.EMERGENCY, Icons.Filled.ShareLocation, "gps share location"),
        ToolDefinition(148, "Emergency Document Access", ToolCategory.EMERGENCY, Icons.Filled.FolderShared, "emergency docs"),
        ToolDefinition(149, "Emergency Message Prep", ToolCategory.EMERGENCY, Icons.Filled.Sms, "sos message template"),
        // 150 - 170 Additional Utility Tools
        ToolDefinition(150, "Flashlight", ToolCategory.UTILITIES, Icons.Filled.FlashlightOn, "torch light"),
        ToolDefinition(151, "Magnifier", ToolCategory.UTILITIES, Icons.Filled.ZoomIn, "zoom camera magnifier"),
        ToolDefinition(152, "Screen Ruler (Calibrated)", ToolCategory.UTILITIES, Icons.Filled.Straighten, "ruler cm inch"),
        ToolDefinition(153, "Compass", ToolCategory.UTILITIES, Icons.Filled.Explore, "compass north direction"),
        ToolDefinition(154, "Device Information", ToolCategory.UTILITIES, Icons.Filled.PhoneAndroid, "device specs cpu ram"),
        ToolDefinition(155, "Battery Information", ToolCategory.UTILITIES, Icons.Filled.BatteryChargingFull, "battery health temp"),
        ToolDefinition(156, "Storage Information", ToolCategory.UTILITIES, Icons.Filled.SdStorage, "disk storage free"),
        ToolDefinition(157, "Network Status", ToolCategory.UTILITIES, Icons.Filled.Wifi, "wifi cellular network"),
        ToolDefinition(158, "Internet Speed Test", ToolCategory.UTILITIES, Icons.Filled.NetworkCheck, "speed test mbps"),
        ToolDefinition(159, "Clipboard Manager", ToolCategory.UTILITIES, Icons.Filled.ContentPaste, "clipboard privacy"),
        ToolDefinition(160, "Image Resizing", ToolCategory.UTILITIES, Icons.Filled.PhotoSizeSelectLarge, "resize image"),
        ToolDefinition(161, "Image Format Conversion", ToolCategory.UTILITIES, Icons.Filled.Transform, "png jpg webp convert"),
        ToolDefinition(162, "PDF Image Export", ToolCategory.UTILITIES, Icons.Filled.BurstMode, "pdf to png image"),
        ToolDefinition(163, "File Compression", ToolCategory.UTILITIES, Icons.Filled.Archive, "zip compress"),
        ToolDefinition(164, "File Extraction", ToolCategory.UTILITIES, Icons.Filled.Unarchive, "unzip extract"),
        ToolDefinition(165, "Document Scanner", ToolCategory.UTILITIES, Icons.Filled.DocumentScanner, "scan document pdf"),
        ToolDefinition(166, "Color Picker", ToolCategory.UTILITIES, Icons.Filled.ColorLens, "hex rgb color picker"),
        ToolDefinition(167, "Drawing Pad", ToolCategory.UTILITIES, Icons.Filled.Brush, "sketch draw canvas"),
        ToolDefinition(168, "Personal QR Identity Card", ToolCategory.UTILITIES, Icons.Filled.QrCode2, "personal qr card"),
        ToolDefinition(169, "Random Number Generator", ToolCategory.UTILITIES, Icons.Filled.Casino, "random rng dice"),
        ToolDefinition(170, "Unit Calculator", ToolCategory.UTILITIES, Icons.Filled.Calculate, "unit math price per unit"),
        // 171 - 175 Five Secure Vaults + 176 Voice Command + 177 Cloud Sync
        ToolDefinition(171, "File Fingerprint Vault", ToolCategory.VAULTS, Icons.Filled.FolderCopy, "file vault aes", moduleLockKey = "VAULT_FILE"),
        ToolDefinition(172, "Video Fingerprint Vault", ToolCategory.VAULTS, Icons.Filled.VideoLibrary, "video vault aes", moduleLockKey = "VAULT_VIDEO"),
        ToolDefinition(173, "Document Fingerprint Vault", ToolCategory.VAULTS, Icons.Filled.Description, "document vault aes", moduleLockKey = "VAULT_DOCUMENT"),
        ToolDefinition(174, "Audio Fingerprint Vault", ToolCategory.VAULTS, Icons.Filled.AudioFile, "audio vault aes", moduleLockKey = "VAULT_AUDIO"),
        ToolDefinition(175, "Image Fingerprint Vault", ToolCategory.VAULTS, Icons.Filled.PhotoLibrary, "image vault aes", moduleLockKey = "VAULT_IMAGE"),
        ToolDefinition(176, "Voice Command Assistant", ToolCategory.UTILITIES, Icons.Filled.RecordVoiceOver, "voice speech command mic"),
        ToolDefinition(177, "E2EE Cloud Sync", ToolCategory.UTILITIES, Icons.Filled.CloudSync, "firebase cloud sync encrypted"),
        ToolDefinition(178, "E-Book Library (Public & Private)", ToolCategory.TEXT_DOCS, Icons.Filled.MenuBook, "ebook book pdf epub upload public private library"),
        ToolDefinition(179, "Daily Faith & Prayer Journal", ToolCategory.ORGANIZER, Icons.Filled.AutoAwesome, "bible verse prayer journal ministry tamil devotional"),
        ToolDefinition(180, "Pomodoro Focus Studio", ToolCategory.DATE_TIME, Icons.Filled.Timer, "pomodoro study focus timer countdown"),
        ToolDefinition(181, "Voice Memo Audio Studio", ToolCategory.UTILITIES, Icons.Filled.GraphicEq, "record audio voice memo player m4a"),
        ToolDefinition(182, "Tithe & Loan Comparator", ToolCategory.FINANCIAL, Icons.Filled.Compare, "tithe offering budget compare loan emi"),
        ToolDefinition(183, "Life Analytics & Insights Studio", ToolCategory.ORGANIZER, Icons.Filled.Insights, "analytics charts dashboard progress summary insights"),
        ToolDefinition(184, "Hardware Biometric & Security Center", ToolCategory.UTILITIES, Icons.Filled.VerifiedUser, "hardware biometric fingerprint keystore signature sha256 security")
    )

    fun byId(id: Int): ToolDefinition? = allTools.find { it.id == id }

    fun search(query: String): List<ToolDefinition> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return allTools
        return allTools.filter {
            it.title.lowercase().contains(q) ||
                it.keywords.lowercase().contains(q) ||
                it.category.defaultTitle.lowercase().contains(q) ||
                it.id.toString() == q
        }
    }

    fun matchVoiceQuery(query: String): Int? {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return null
        if (q.contains("wallet") || q.contains("vault")) {
            return when {
                q.contains("video") -> 172
                q.contains("doc") -> 173
                q.contains("audio") -> 174
                q.contains("image") || q.contains("photo") -> 175
                else -> 171
            }
        }
        if (q.contains("calculator") && !q.contains("emi") && !q.contains("gst") && !q.contains("interest") && !q.contains("percent") && !q.contains("age") && !q.contains("discount") && !q.contains("salary") && !q.contains("unit")) {
            return 0
        }
        return allTools.maxByOrNull { tool ->
            val tLower = tool.title.lowercase()
            val kwLower = tool.keywords.lowercase()
            when {
                tLower == q -> 100
                tLower.contains(q) -> 80
                q.split(" ").filter { it.length > 2 }.count { token -> tLower.contains(token) || kwLower.contains(token) } * 15 > 0 ->
                    q.split(" ").filter { it.length > 2 }.count { token -> tLower.contains(token) || kwLower.contains(token) } * 15
                else -> 0
            }
        }?.let { best ->
            val tLower = best.title.lowercase()
            val kwLower = best.keywords.lowercase()
            val tokens = q.split(" ").filter { it.length > 2 }
            val matched = tLower.contains(q) || tokens.any { tLower.contains(it) || kwLower.contains(it) }
            if (matched) best.id else null
        }
    }
}
