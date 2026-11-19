package com.example.ui.i18n

data class FarmPlanningStrings(
    val tabFarms: String,
    val tabPlots: String,
    val tabSessions: String,
    val createFarmFlowTitle: String,
    val stepFarmInfo: String,
    val stepPlotSetup: String,
    val stepCropPlanning: String,
    val stepReview: String,
    val areaUnitLabel: String,
    val managementTypeLabel: String,
    val ownerManaged: String,
    val partnerManaged: String,
    val locationLabel: String,
    val plotsCountOptional: String,
    val notesLabel: String,
    val nextButton: String,
    val backButton: String,
    val addPlotButton: String,
    val plotNameLabel: String,
    val plotAreaLabel: String,
    val configuredPlotArea: String,
    val remainingFarmArea: String,
    val skipPlotsManageAsWhole: String,
    val sessionNameLabel: String,
    val seasonLabel: String,
    val cropModeLabel: String,
    val singleCropMode: String,
    val intercropMode: String,
    val intercropRatioLabel: String,
    val mainCropLabel: String,
    val intercropLabel: String,
    val expectedDurationLabel: String,
    val expectedHarvestLabel: String,
    val actualHarvestLabel: String,
    val recalculateSuggested: String,
    val archiveFarmConfirm: String,
    val archiveFarmWarning: String,
    val archivePlotConfirm: String,
    val noFarmsYet: String,
    val addFirstFarm: String,
    val farmCreatedSuccess: String,
    val plotAddedSuccess: String,
    val sessionCreatedSuccess: String
)

val MarathiFarmPlanningStrings = FarmPlanningStrings(
    tabFarms = "शेती व गट",
    tabPlots = "प्लॉट / तुकडे",
    tabSessions = "पीक नियोजन व हंगाम",
    createFarmFlowTitle = "नवीन शेत तयार करा",
    stepFarmInfo = "१. शेत माहिती",
    stepPlotSetup = "२. तुकडे / प्लॉट",
    stepCropPlanning = "३. पीक नियोजन",
    stepReview = "४. तपासणी",
    areaUnitLabel = "क्षेत्रफळ एकक",
    managementTypeLabel = "व्यवस्थापन प्रकार",
    ownerManaged = "स्वतः व्यवस्थापित",
    partnerManaged = "भागीदारी / बटाई व्यवस्थापित",
    locationLabel = "गाव / ठिकाण",
    plotsCountOptional = "प्लॉट्सची संख्या (ऐच्छिक)",
    notesLabel = "टीप (ऐच्छिक)",
    nextButton = "पुढे चला",
    backButton = "मागे",
    addPlotButton = "+ प्लॉट जोडा",
    plotNameLabel = "प्लॉटचे नाव / नंबर",
    plotAreaLabel = "प्लॉटचे क्षेत्रफळ",
    configuredPlotArea = "नियोजित प्लॉट क्षेत्रफळ",
    remainingFarmArea = "उरलेले अनिर्धारित क्षेत्र",
    skipPlotsManageAsWhole = "संपूर्ण शेत एकच युनिट म्हणून ठेवा (प्लॉट नको)",
    sessionNameLabel = "हंगामाचे नाव (उदा. खरीप २०२६)",
    seasonLabel = "हंगाम",
    cropModeLabel = "पीक पद्धत",
    singleCropMode = "एकल पीक",
    intercropMode = "आंतरपीक (Intercrop)",
    intercropRatioLabel = "आंतरपीक प्रमाण (उदा. ६:१)",
    mainCropLabel = "मुख्य पीक",
    intercropLabel = "सहकारी / आंतरपीक",
    expectedDurationLabel = "अपेक्षित कालावधी (दिवस)",
    expectedHarvestLabel = "अपेक्षित काढणी तारीख",
    actualHarvestLabel = "प्रत्यक्ष काढणी तारीख",
    recalculateSuggested = "प्रमाणानुसार वाटप सुचवा",
    archiveFarmConfirm = "शेत दप्तरी जमा करा (Archive)",
    archiveFarmWarning = "तुम्हाला नक्की हे शेत दप्तरी जमा करायचे आहे का? मागील सर्व हिशोब आणि नोंदी सुरक्षित राहतील.",
    archivePlotConfirm = "प्लॉट दप्तरी जमा करा (Archive)",
    noFarmsYet = "अद्याप कोणतेही शेत जोडलेले नाही.",
    addFirstFarm = "+ पहिले शेत जोडा",
    farmCreatedSuccess = "शेत यशस्वीरित्या तयार झाले!",
    plotAddedSuccess = "प्लॉट यशस्वीरित्या जोडला!",
    sessionCreatedSuccess = "पीक नियोजन यशस्वीरित्या जतन झाले!"
)

val EnglishFarmPlanningStrings = FarmPlanningStrings(
    tabFarms = "Farms",
    tabPlots = "Plots",
    tabSessions = "Crop Sessions",
    createFarmFlowTitle = "Create New Farm",
    stepFarmInfo = "1. Farm Info",
    stepPlotSetup = "2. Plots",
    stepCropPlanning = "3. Crop Plan",
    stepReview = "4. Review",
    areaUnitLabel = "Area Unit",
    managementTypeLabel = "Management Type",
    ownerManaged = "Owner Managed",
    partnerManaged = "Partner Managed (Batai)",
    locationLabel = "Location / Village",
    plotsCountOptional = "Number of Plots (Optional)",
    notesLabel = "Notes (Optional)",
    nextButton = "Next",
    backButton = "Back",
    addPlotButton = "+ Add Plot",
    plotNameLabel = "Plot Name / Number",
    plotAreaLabel = "Plot Area",
    configuredPlotArea = "Configured Plot Area",
    remainingFarmArea = "Remaining Unallocated Area",
    skipPlotsManageAsWhole = "Manage farm as a whole (No separate plots)",
    sessionNameLabel = "Session Name (e.g. Kharif 2026)",
    seasonLabel = "Season",
    cropModeLabel = "Cropping Mode",
    singleCropMode = "Single Crop",
    intercropMode = "Intercrop",
    intercropRatioLabel = "Intercrop Ratio (e.g. 6:1)",
    mainCropLabel = "Main Crop",
    intercropLabel = "Companion / Intercrop",
    expectedDurationLabel = "Expected Duration (Days)",
    expectedHarvestLabel = "Expected Harvest Date",
    actualHarvestLabel = "Actual Harvest Date",
    recalculateSuggested = "Auto-suggest from ratio",
    archiveFarmConfirm = "Archive Farm",
    archiveFarmWarning = "Are you sure you want to archive this farm? All historical financial and crop records will be safely preserved.",
    archivePlotConfirm = "Archive Plot",
    noFarmsYet = "No farms added yet.",
    addFirstFarm = "+ Create First Farm",
    farmCreatedSuccess = "Farm created successfully in cloud!",
    plotAddedSuccess = "Plot added successfully!",
    sessionCreatedSuccess = "Crop planning session created successfully!"
)

class AppStrings(val isMarathi: Boolean) {
    val appName: String = if (isMarathi) "कृषीमित्र" else "KrishiMitra"
    val appTagline: String = if (isMarathi) "ॲग्रोनॉमिक ओएस" else "Agronomic OS"
    val tabLogin: String = if (isMarathi) "लॉगिन" else "Log In"
    val tabRegister: String = if (isMarathi) "नोंदणी" else "Register"
    val loginButton: String = if (isMarathi) "लॉगिन करा" else "Log In"
    val notRegisteredPrompt: String = if (isMarathi) "स्मार्ट कृषीवर नवीन आहात? खाते तयार करा" else "New to Smart Krushi? Create account"
    val alreadyRegisteredPrompt: String = if (isMarathi) "आधीच खाते आहे का? लॉगिन करा" else "Already have an account? Log in"
    val setupPinTitle: String = if (isMarathi) "नवीन खाते तयार करा" else "Create your account"
    val setupPinSubtitle: String = if (isMarathi) "तुमची शेती, पिके आणि हिशोब एकाच ठिकाणी व्यवस्थापित करा." else "Manage your farms, crops and expenses in one place."
    val loginTitle: String = if (isMarathi) "पुन्हा स्वागत आहे" else "Welcome back"
    val loginSubtitle: String = if (isMarathi) "तुमच्या शेतीचे व्यवस्थापन करण्यासाठी साइन इन करा." else "Sign in to manage your farm."
    val welcomeBack: String = if (isMarathi) "रामराम," else "Welcome back,"
    val farmerNameLabel: String = if (isMarathi) "संपूर्ण नाव" else "Full Name"
    val farmerNameHint: String = if (isMarathi) "उदा. संदीप विठ्ठल पाटील" else "e.g. Ramesh Kumar"
    val phoneLabel: String = if (isMarathi) "मोबाईल नंबर" else "Phone Number"
    val phoneHint: String = if (isMarathi) "उदा. ९८७६५४३२१०" else "10-digit mobile number"
    val villageLabel: String = if (isMarathi) "गाव आणि तालुका" else "Village & Taluka"
    val villageHint: String = if (isMarathi) "उदा. बारामती, जि. पुणे" else "e.g. Baramati, Dist. Pune"
    val pinLabel: String = if (isMarathi) "सुरक्षा पिन / पासवर्ड" else "PIN / Password"
    val pinPrompt: String = if (isMarathi) "६-अंकी सुरक्षा पिन" else "6-digit security PIN"
    val confirmPinPrompt: String = if (isMarathi) "पिनची पुष्टी करा" else "Confirm PIN / Password"
    val registerButton: String = if (isMarathi) "खाते तयार करा" else "Create Account"
    val unlockButton: String = if (isMarathi) "नोंदवही उघडा" else "Unlock Farm Book"
    val quickDemoButton: String = if (isMarathi) "डेमो शेतकरी लॉगिन (जलद चाचणी)" else "Quick Demo Farmer Login"
    val quickDemoDesc: String = if (isMarathi) "नमुना शेताचा डेटा लगेच पाहण्यासाठी १-क्लिक लॉगिन" else "1-Click instant access with sample farm data"
    val keypadClear: String = if (isMarathi) "साफ करा" else "Clear"
    val keypadDelete: String = if (isMarathi) "हटवा" else "Delete"
    val pinMismatchError: String = if (isMarathi) "दोन्ही पिन जुळत नाहीत! कृपया पुन्हा तपासा." else "PINs do not match! Please check and try again."
    val pinLengthError: String = if (isMarathi) "कृपया अचूक ६ अंकांचा पिन टाका." else "Please enter an exact 6-digit PIN."
    val wrongPinError: String = if (isMarathi) "चुकीचा पिन! कृपया बरोबर पिन टाका किंवा रीसेट करा." else "Incorrect PIN! Please try again or reset."
    val fillAllFieldsError: String = if (isMarathi) "कृपया आवश्यक माहिती व प्रमाण भरा." else "Please enter valid details and amount."
    val invalidPhoneError: String = if (isMarathi) "कृपया वैध १०-अंकी मोबाईल नंबर टाका." else "Please enter a valid 10-digit mobile number."
    val registrationSuccess: String = if (isMarathi) "नोंदणी यशस्वी झाली! स्वागत आहे." else "Registration completed successfully! Welcome."
    val forgotPinText: String = if (isMarathi) "पिन विसरलात का? नवीन पिन सेट करा" else "Forgot PIN? Reset & setup new PIN"
    val resetPinDialogTitle: String = if (isMarathi) "पिन रीसेट करायचा आहे का?" else "Reset Security PIN?"
    val resetPinDialogMessage: String = if (isMarathi) "आधीचा पिन रीसेट करून तुम्हाला नवीन पिन सेट करता येईल. तुम्ही पुढे सुरू ठेवू इच्छिता?" else "Resetting will allow you to configure a fresh PIN and update your farmer details. Do you want to proceed?"
    val resetConfirmButton: String = if (isMarathi) "होय, रीसेट करा" else "Yes, Reset PIN"
    val cancelButton: String = if (isMarathi) "रद्द करा" else "Cancel"
    val selectLanguage: String = if (isMarathi) "भाषा निवडा" else "Select Language"
    val currentLanguageLabel: String = if (isMarathi) "सध्याची भाषा: मराठी" else "Current Language: English"
    val switchLanguageText: String = if (isMarathi) "English मध्ये बदला" else "मराठी मध्ये बदला"
    val themeModeLabel: String = if (isMarathi) "स्क्रीन मोड" else "Screen Mode"
    val lightTheme: String = if (isMarathi) "दिवस (Light)" else "Day (Light)"
    val darkTheme: String = if (isMarathi) "रात्र (Dark)" else "Night (Dark)"
    val systemTheme: String = if (isMarathi) "सिस्टम प्रमाणे" else "System Default"
    val dashboardTitle: String = if (isMarathi) "शेती डॅशबोर्ड" else "Farm Dashboard"
    val activeFarmLabel: String = if (isMarathi) "सक्रिय शेत" else "Active Farm"
    val logoutButton: String = if (isMarathi) "बाहेर पडा (Lock)" else "Lock App"
    val quickStatsTitle: String = if (isMarathi) "शेती नोंदी व मुख्य विभाग" else "Farm Modules & Records"
    val activeCrops: String = if (isMarathi) "पिके व पेरणी" else "Crops & Sowing"
    val sharedAgreements: String = if (isMarathi) "बटाई / वाटणी हिशोब" else "Bataai / Shared Agreements"
    val labourAttendance: String = if (isMarathi) "मजूर व हजेरी नोंद" else "Labour & Attendance"
    val inventoryStock: String = if (isMarathi) "खते, बियाणे व साठा" else "Fertilizers & Inventory"
    val irrigationSchedules: String = if (isMarathi) "पाणी व सिंचन वेळापत्रक" else "Irrigation Schedule"
    val pdfReports: String = if (isMarathi) "नफा-तोटा PDF रिपोर्ट" else "Profit & Loss PDF"
    val comingNextNote: String = if (isMarathi) "पिन अनलॉक यशस्वी झाला. मुख्य शेती विभाग जोडण्यासाठी सज्ज!" else "PIN unlock verified. Ready for farm cycle management!"
    val securityBadge: String = if (isMarathi) "१००% सुरक्षित शेतकरी नोंदणी" else "100% Secure Farm Records"
    val farmCropTrackerTitle: String = if (isMarathi) "शेत व पीक नोंदणी (Crop Tracker)" else "Farm & Crop Cycle Tracker"
    val registerFarmTab: String = if (isMarathi) "शेत नोंदणी" else "Register Farm"
    val registerCropTab: String = if (isMarathi) "नवीन पीक नोंदवा" else "Add Crop Cycle"
    val activeCropsTab: String = if (isMarathi) "सक्रिय पिके" else "Active Crops"
    val farmNameLabel: String = if (isMarathi) "शेताचे नाव / ओळख" else "Farm Name / Nickname"
    val farmNameHint: String = if (isMarathi) "उदा. घरचे मुख्य शेत किंवा मळ्याचे शेत" else "e.g. Home Farm or North Plot"
    val gatNumberLabel: String = if (isMarathi) "गट नंबर / सर्व्हे नंबर" else "Gat / Survey Number"
    val gatNumberHint: String = if (isMarathi) "उदा. १४२/२ किंवा ८९" else "e.g. 142/2 or 89"
    val totalAreaSection: String = if (isMarathi) "शेताचे एकूण क्षेत्र (एकर आणि गुंठे)" else "Total Farm Land Area (Acres & Gunthas)"
    val acresLabel: String = if (isMarathi) "एकर (Acres)" else "Acres"
    val gunthasLabel: String = if (isMarathi) "गुंठे (Gunthas - ० ते ३९)" else "Gunthas (0 to 39)"
    val soilTypeLabel: String = if (isMarathi) "जमिनीचा / मातीचा प्रकार" else "Soil Type"
    val selectSoilTypePrompt: String = if (isMarathi) "जमिनीचा प्रकार निवडा" else "Select Soil Type"
    val waterSourceLabel: String = if (isMarathi) "पाण्याचा मुख्य स्रोत" else "Primary Water Source"
    val selectWaterSourcePrompt: String = if (isMarathi) "पाण्याचा स्रोत निवडा" else "Select Water Source"
    val saveFarmButton: String = if (isMarathi) "शेत नोंदणी जतन करा" else "Save Farm Details"
    val farmSavedSuccess: String = if (isMarathi) "शेताची नोंद यशस्वीरित्या जतन झाली!" else "Farm registered successfully!"
    val selectFarmForCropLabel: String = if (isMarathi) "पिकासाठी शेत निवडा" else "Select Farm for Crop"
    val cropNameLabel: String = if (isMarathi) "पिकाचे नाव" else "Crop Name"
    val cropNameHint: String = if (isMarathi) "उदा. ऊस, सोयाबीन, कापूस, कांदा" else "e.g. Sugarcane, Soybean, Cotton, Onion"
    val cropVarietyLabel: String = if (isMarathi) "वाण / व्हरायटी" else "Variety / Hybrid"
    val cropVarietyHint: String = if (isMarathi) "उदा. फुले २६५, JS ३३५, पंचगंगा" else "e.g. Phule 265, JS-335, Panchganga"
    val sowingDateLabel: String = if (isMarathi) "पेरणी / लागवड तारीख" else "Sowing / Plantation Date"
    val selectSowingDateButton: String = if (isMarathi) "कॅलेंडरमधून तारीख निवडा" else "Select Date from Calendar"
    val cropAreaLabel: String = if (isMarathi) "पिकाखालील क्षेत्र (एकर)" else "Area under this Crop (Acres)"
    val cropStageLabel: String = if (isMarathi) "पिकाची सद्य अवस्था" else "Current Crop Stage"
    val cropNotesLabel: String = if (isMarathi) "काही विशेष नोंदी (ऐच्छिक)" else "Special Notes / Log (Optional)"
    val cropNotesHint: String = if (isMarathi) "उदा. खते दिली, कीटकनाशक फवारणी झाली" else "e.g. First fertilizer dose completed, drip running"
    val saveCropButton: String = if (isMarathi) "पीक नोंद जतन करा" else "Save Crop Cycle"
    val cropSavedSuccess: String = if (isMarathi) "पिकाची नोंद यशस्वीरित्या जतन झाली!" else "Crop cycle added successfully!"
    val daysSinceSowing: String = if (isMarathi) "दिवस झाले" else "days ago"
    val noCropsYet: String = if (isMarathi) "अद्याप कोणतीही पिके नोंदवलेली नाहीत." else "No crops registered yet."
    val addFirstCropPrompt: String = if (isMarathi) "नवीन पीक जोडण्यासाठी वरील 'नवीन पीक नोंदवा' टॅबवर क्लिक करा." else "Tap 'Add Crop Cycle' tab above to record your first crop."
    val selectDateTitle: String = if (isMarathi) "पेरणीची तारीख निवडा" else "Select Sowing Date"
    val confirmDateButton: String = if (isMarathi) "तारीख निश्चित करा" else "Confirm Date"
    val expenseIncomeTitle: String = if (isMarathi) "खर्च, उत्पन्न व बटाई हिशोब (Bataai Tracker)" else "Expense, Income & Bataai Tracker"
    val transactionsTab: String = if (isMarathi) "हिशोब व आढावा" else "Records & Summary"
    val recordExpenseTab: String = if (isMarathi) "खर्च नोंदवा" else "Add Expense"
    val recordIncomeTab: String = if (isMarathi) "उत्पन्न नोंदवा" else "Add Income"
    val totalIncomeLabel: String = if (isMarathi) "एकूण उत्पन्न" else "Total Income"
    val totalExpenseLabel: String = if (isMarathi) "एकूण खर्च" else "Total Expenses"
    val netProfitLabel: String = if (isMarathi) "निव्वळ नफा" else "Net Profit"
    val myShareLabel: String = if (isMarathi) "माझा हिस्सा" else "My Share"
    val partnerShareLabel: String = if (isMarathi) "वाटणीदाराचा हिस्सा" else "Partner's Share"
    val bataaiAgreementSection: String = if (isMarathi) "बटाई / वाटणी करार (Bataai)" else "Bataai / Shared Agreement"
    val enableBataaiSwitch: String = if (isMarathi) "हा व्यवहार बटाई वाटणीदारासोबत विभागणी करायचा आहे का?" else "Share this transaction with Bataai partner?"
    val partnerNameLabel: String = if (isMarathi) "वाटणीदाराचे नाव" else "Partner Name"
    val partnerNameHint: String = if (isMarathi) "उदा. भाऊसाहेब पाटील" else "e.g. Bhausaheb Patil"
    val sharingRatioLabel: String = if (isMarathi) "वाटणीचे प्रमाण (शेतकरी % - भागीदार %)" else "Sharing Ratio (Farmer % - Partner %)"
    val ratio5050: String = if (isMarathi) "५०% - ५०%" else "50% - 50%"
    val ratio6040: String = if (isMarathi) "६०% - ४०%" else "60% - 40%"
    val ratio7030: String = if (isMarathi) "७०% - ३०%" else "70% - 30%"
    val amountLabel: String = if (isMarathi) "रक्कम (₹)" else "Amount (₹)"
    val amountHint: String = if (isMarathi) "उदा. ४५००" else "e.g. 4500"
    val categoryLabel: String = if (isMarathi) "खर्च प्रवर्ग" else "Expense Category"
    val subCategoryLabel: String = if (isMarathi) "तपशील / इनपुट" else "Item / Details"
    val saveExpenseButton: String = if (isMarathi) "खर्च नोंद जतन करा" else "Save Expense Record"
    val saveIncomeButton: String = if (isMarathi) "उत्पन्न नोंद जतन करा" else "Save Income Record"
    val expenseSavedSuccess: String = if (isMarathi) "खर्च नोंद यशस्वीरित्या जतन झाली!" else "Expense recorded successfully!"
    val incomeSavedSuccess: String = if (isMarathi) "उत्पन्न नोंद यशस्वीरित्या जतन झाली!" else "Income recorded successfully!"
    val fertilizersCategory: String = if (isMarathi) "खते (Fertilizers)" else "Fertilizers"
    val machineryCategory: String = if (isMarathi) "यंत्रसामग्री (Machinery)" else "Machinery"
    val chemicalsCategory: String = if (isMarathi) "औषधे (Chemicals)" else "Chemicals"
    val seedsCategory: String = if (isMarathi) "बियाणे (Seeds)" else "Seeds"
    val labourCategory: String = if (isMarathi) "मजुरी (Labour)" else "Labour"
    val saleCategory: String = if (isMarathi) "बाजार विक्री (Produce Sale)" else "Crop Produce Sale"
    val allCropsFilter: String = if (isMarathi) "सर्व पिके" else "All Crops"
    val noTransactionsYet: String = if (isMarathi) "अद्याप कोणताही खर्च किंवा उत्पन्न नोंदवलेले नाही." else "No transactions recorded yet."
    val liveSplitPreview: String = if (isMarathi) "थेट वाटणी विभागणी अंदाज:" else "Live Share Split Preview:"
    val inventoryTitle: String = if (isMarathi) "खते, बियाणे व साठा व्यवस्थापन" else "Fertilizers, Seeds & Inventory"
    val inventoryStockTab: String = if (isMarathi) "उपलब्ध साठा" else "Current Stock"
    val addPurchaseTab: String = if (isMarathi) "नवीन खरेदी (+ खरेदी)" else "Add Purchase"
    val logUsageTab: String = if (isMarathi) "वापर नोंद (+ वापर)" else "Log Usage"
    val itemNameLabel: String = if (isMarathi) "साहित्याचे / खताचे नाव" else "Item / Material Name"
    val itemNameHint: String = if (isMarathi) "उदा. युरिया, 10:26:26, DAP, बुरशीनाशक" else "e.g. Urea, 10:26:26, DAP, Fungicide"
    val quantityLabel: String = if (isMarathi) "खरेदी नग / प्रमाण" else "Quantity Purchased"
    val quantityHint: String = if (isMarathi) "उदा. १०" else "e.g. 10"
    val unitLabel: String = if (isMarathi) "एकक (Unit)" else "Unit"
    val unitPriceLabel: String = if (isMarathi) "दर प्रति एकक (₹)" else "Price per Unit (₹)"
    val unitPriceHint: String = if (isMarathi) "उदा. २७०" else "e.g. 270"
    val supplierLabel: String = if (isMarathi) "दुकान / कृषी केंद्र" else "Supplier / Shop Name"
    val supplierHint: String = if (isMarathi) "उदा. कृषी सेवा केंद्र, बारामती" else "e.g. Krishi Seva Kendra, Baramati"
    val lowStockThresholdLabel: String = if (isMarathi) "किमान साठा इशारा मर्यादा (Alert Limit)" else "Low Stock Alert Threshold"
    val lowStockThresholdHint: String = if (isMarathi) "उदा. २ (दोन गोण्या उरल्यावर इशारा)" else "e.g. 2 (Alert when <= 2 units remain)"
    val autoExpenseSwitchLabel: String = if (isMarathi) "या खरेदीचा खर्च आपोआप खर्च नोंदवहीत जोडा (Auto-Expense Link)" else "Auto-Add this purchase to Farm Expenses"
    val savePurchaseButton: String = if (isMarathi) "साठा खरेदी जतन करा" else "Save Inventory Purchase"
    val purchaseSavedSuccess: String = if (isMarathi) "साठा खरेदी यशस्वीरित्या नोंदवली व खर्चात जोडली!" else "Inventory purchase saved and added to expenses!"
    val selectItemToUse: String = if (isMarathi) "वापरलेले साहित्य निवडा" else "Select Item Used"
    val quantityToUse: String = if (isMarathi) "वापरलेले प्रमाण" else "Quantity Used"
    val purposeLabel: String = if (isMarathi) "वापराचा हेतू / कार्य" else "Purpose of Application"
    val purposeHint: String = if (isMarathi) "उदा. पेरणीवेळी पहिला डोस, दुसरी फवारणी" else "e.g. 1st basal dose, 2nd spray"
    val saveUsageButton: String = if (isMarathi) "वापर नोंद जतन करा" else "Save Usage Log"
    val usageSavedSuccess: String = if (isMarathi) "साठ्यातून प्रमाण वजा झाले व वापर नोंदला!" else "Stock deducted and usage logged successfully!"
    val lowStockAlertBanner: String = if (isMarathi) "⚠️ सावधान: हा साठा संपत आला आहे!" else "⚠️ Warning: Low Stock Alert!"
    val remainingStockLabel: String = if (isMarathi) "शिल्लक साठा" else "Remaining Stock"
    val totalPurchasedLabel: String = if (isMarathi) "एकूण खरेदी" else "Total Bought"
    val noInventoryItems: String = if (isMarathi) "अद्याप कोणताही साठा नोंदवलेला नाही." else "No inventory items registered yet."
    val noUsagesYet: String = if (isMarathi) "अद्याप कोणताही वापर नोंदवलेला नाही." else "No usage records logged yet."
    val usageHistory: String = if (isMarathi) "साठा वापर इतिहास (Usage Log)" else "Stock Usage History"
    val labourTitle: String = if (isMarathi) "कामगार व मजुरी व्यवस्थापन" else "Labour & Wage Management"
    val workerProfilesTab: String = if (isMarathi) "मजूर यादी" else "Worker List"
    val attendanceTab: String = if (isMarathi) "दैनिक हजेरी" else "Daily Attendance"
    val wagesAdvanceTab: String = if (isMarathi) "उचल व हिशोब" else "Wages & Advance"
    val addWorkerTab: String = if (isMarathi) "नवीन मजूर जोडा" else "Add Worker"
    val workerNameLabel: String = if (isMarathi) "मजुराचे / कामगाराचे नाव" else "Worker's Full Name"
    val workerNameHint: String = if (isMarathi) "उदा. लक्ष्मण शिंदे, बाळू जाधव" else "e.g. Laxman Shinde, Balu Jadhav"
    val workerPhoneLabel: String = if (isMarathi) "मोबाईल नंबर (ऐच्छिक)" else "Mobile Phone (Optional)"
    val workerPhoneHint: String = if (isMarathi) "उदा. ९८२२०१२३४५" else "e.g. 9822012345"
    val workerTypeLabel: String = if (isMarathi) "कामगार प्रकार" else "Worker Category"
    val typeFamily: String = if (isMarathi) "घरचे (Family)" else "Family"
    val typeCasual: String = if (isMarathi) "रोजंदारी / दैनिक (Casual)" else "Casual / Daily Wage"
    val typeContract: String = if (isMarathi) "सालदार / महिना करार (Contract)" else "Monthly Contract / Saldar"
    val dailyWageRateLabel: String = if (isMarathi) "दैनिक मजुरी दर (₹ रोज)" else "Daily Wage Rate (₹ / Day)"
    val dailyWageRateHint: String = if (isMarathi) "उदा. ३५०" else "e.g. 350"
    val monthlySalaryLabel: String = if (isMarathi) "मासिक पगार (₹ महिना)" else "Monthly Salary (₹ / Month)"
    val monthlySalaryHint: String = if (isMarathi) "उदा. १२०००" else "e.g. 12000"
    val workerSpecialtyLabel: String = if (isMarathi) "कामाचे स्वरूप / कौशल्य" else "Task Specialty / Skills"
    val workerSpecialtyHint: String = if (isMarathi) "उदा. खुरपणी, कापणी, ट्रॅक्टर चालक" else "e.g. Weeding, Harvesting, Tractor Driver"
    val saveWorkerButton: String = if (isMarathi) "मजूर प्रोफाइल जतन करा" else "Save Worker Profile"
    val workerSavedSuccess: String = if (isMarathi) "कामगाराची माहिती यशस्वीरित्या जतन झाली!" else "Worker profile saved successfully!"
    val selectWorkerLabel: String = if (isMarathi) "कामगार निवडा" else "Select Worker"
    val attendanceDateLabel: String = if (isMarathi) "हजेरीची तारीख" else "Attendance Date"
    val statusFullDay: String = if (isMarathi) "पूर्ण दिवस (१.०)" else "Full Day (1.0)"
    val statusHalfDay: String = if (isMarathi) "अर्धा दिवस (०.५)" else "Half Day (0.5)"
    val statusAbsent: String = if (isMarathi) "गैरहजर (०)" else "Absent (0)"
    val statusOvertime: String = if (isMarathi) "जादा वेळ / ओव्हरटाईम" else "Overtime (1.5)"
    val taskActivityLabel: String = if (isMarathi) "कामाचे नाव / स्वरूप" else "Activity / Task Name"
    val taskActivityHint: String = if (isMarathi) "उदा. पेरणी, खुरपणी, कापणी, फवारणी, पाणी देणे" else "e.g. Sowing, Weeding, Harvesting, Spraying, Drip"
    val selectCropForLabourLabel: String = if (isMarathi) "संबंधित शेत पीक निवडा" else "Link to Active Farm Crop"
    val saveAttendanceButton: String = if (isMarathi) "हजेरी नोंद जतन करा" else "Save Attendance Entry"
    val attendanceSavedSuccess: String = if (isMarathi) "कामगाराची दैनिक हजेरी नोंदवली!" else "Daily attendance recorded successfully!"
    val todayAttendanceSummary: String = if (isMarathi) "आजची हजेरी स्थिती" else "Today's Attendance Status"
    val presentWorkersLabel: String = if (isMarathi) "उपस्थित मजूर" else "Present Workers"
    val absentWorkersLabel: String = if (isMarathi) "गैरहजर" else "Absent"
    val totalDayWageLabel: String = if (isMarathi) "आजची एकूण मजुरी" else "Total Day Wage Payable"
    val payoutTypeLabel: String = if (isMarathi) "पेमेंट प्रकार" else "Payout Type"
    val payoutAdvance: String = if (isMarathi) "उचल (Advance)" else "Advance"
    val payoutSettlement: String = if (isMarathi) "मजुरी हिशोब / पगार वाटप (Settlement)" else "Wage Settlement / Salary"
    val payoutAmountLabel: String = if (isMarathi) "रक्कम (₹)" else "Amount (₹)"
    val payoutAmountHint: String = if (isMarathi) "उदा. ५०० किंवा २०००" else "e.g. 500 or 2000"
    val payoutNotesLabel: String = if (isMarathi) "नोंद / कारण (ऐच्छिक)" else "Notes / Reason (Optional)"
    val payoutNotesHint: String = if (isMarathi) "उदा. सणासाठी उचल, आठवडे हिशोब" else "e.g. Festival advance, weekly settlement"
    val autoExpenseLabourSwitch: String = if (isMarathi) "या मजुरी/उचलची नोंद आपोआप शेती खर्चात करा (Auto-Expense Link)" else "Auto-link this payout into Farm Expenses"
    val recordPayoutButton: String = if (isMarathi) "रक्कम वाटप नोंदवा" else "Record Payment / Advance"
    val payoutRecordedSuccess: String = if (isMarathi) "उचल / मजुरी हिशोब यशस्वीरित्या नोंदवला!" else "Payment / Advance recorded successfully!"
    val totalEarnedWageLabel: String = if (isMarathi) "कमावलेली मजुरी" else "Earned Wages"
    val totalAdvancePaidLabel: String = if (isMarathi) "दिलेली उचल" else "Advance Paid"
    val remainingBalanceLabel: String = if (isMarathi) "शिल्लक बाकी (देणे)" else "Payable Balance"
    val settleWageButton: String = if (isMarathi) "हिशोब चुकता करा" else "Settle Wage Balance"
    val quickAdvanceButton: String = if (isMarathi) "+ उचल द्या" else "+ Give Advance"
    val noWorkersYet: String = if (isMarathi) "अद्याप कोणतेही कामगार जोडलेले नाहीत." else "No workers registered yet."
    val noAttendancesYet: String = if (isMarathi) "या तारखेसाठी कोणतीही हजेरी नोंदवलेली नाही." else "No attendance logged for this date."
    val noPayoutsYet: String = if (isMarathi) "कोणतीही उचल किंवा हिशोब नोंदवलेला नाही." else "No advances or wage payments logged yet."
    val quickAttendanceHelper: String = if (isMarathi) "जलद हजेरी: प्रत्येकाचे उपस्थिती बटण टॅप करा." else "Quick Attendance: Tap status button for each worker."
    val harvestSaleTitle: String = if (isMarathi) "काढणी, साठा व शेतमाल विक्री" else "Harvest, Stock & Produce Sales"
    val harvestsTab: String = if (isMarathi) "काढणी नोंदी" else "Harvest Records"
    val stockLotsTab: String = if (isMarathi) "शेतमाल साठा (Lots)" else "Produce Stock (Lots)"
    val buyersTab: String = if (isMarathi) "व्यापारी / खरेदीदार" else "Buyers Directory"
    val salesTab: String = if (isMarathi) "माल विक्री व उत्पन्न" else "Sales & Income"
    val addHarvestTab: String = if (isMarathi) "+ नवीन काढणी" else "+ Record Harvest"
    val recordSaleTab: String = if (isMarathi) "+ माल विक्री नोंद" else "+ Record Sale"
    val addBuyerTab: String = if (isMarathi) "+ व्यापारी जोडा" else "+ Add Buyer"
    val harvestDateLabel: String = if (isMarathi) "काढणी तारीख" else "Harvest Date"
    val harvestQuantityLabel: String = if (isMarathi) "काढणी प्रमाण (उत्पादन)" else "Harvest Quantity"
    val harvestQualityLabel: String = if (isMarathi) "प्रत / दर्जेदार ग्रेड (ऐच्छिक)" else "Quality / Grade (Optional)"
    val saveHarvestButton: String = if (isMarathi) "काढणी नोंद जतन करा" else "Save Harvest Record"
    val harvestSavedSuccess: String = if (isMarathi) "काढणी नोंदवून शेतमाल साठ्यात जोडली!" else "Harvest recorded and added to Produce Stock!"
    val lotAvailableStock: String = if (isMarathi) "विक्रीसाठी उपलब्ध साठा" else "Available Stock"
    val lotInitialStock: String = if (isMarathi) "एकूण काढलेले उत्पादन" else "Initial Harvested"
    val lotSoldStock: String = if (isMarathi) "विकलेला साठा" else "Quantity Sold"
    val buyerNameLabel: String = if (isMarathi) "व्यापाऱ्याचे / खरेदीदाराचे नाव" else "Buyer / Trader Name"
    val buyerPhoneLabel: String = if (isMarathi) "मोबाईल नंबर (ऐच्छिक)" else "Mobile Number (Optional)"
    val buyerAddressLabel: String = if (isMarathi) "बाजार समिती / पत्ता" else "Mandi / Address"
    val saveBuyerButton: String = if (isMarathi) "व्यापारी नोंद जतन करा" else "Save Buyer Profile"
    val buyerSavedSuccess: String = if (isMarathi) "व्यापाऱ्याची माहिती यशस्वीरित्या जतन झाली!" else "Buyer profile saved successfully!"
    val quantitySoldLabel: String = if (isMarathi) "विकलेले प्रमाण" else "Quantity Sold"
    val pricePerUnitLabel: String = if (isMarathi) "प्रति युनिट दर (₹/दर)" else "Price per Unit (₹)"
    val totalSaleAmountLabel: String = if (isMarathi) "एकूण विक्री मूल्य" else "Total Sale Value"
    val amountReceivedLabel: String = if (isMarathi) "प्राप्त रक्कम (₹)" else "Payment Received (₹)"
    val saleCashReceiverLabel: String = if (isMarathi) "ही रक्कम कोणाला मिळाली?" else "Who received this payment?"
    val saleCashReceiverRequired: String = if (isMarathi) "हिशोबासाठी रक्कम मिळालेली व्यक्ती निवडा." else "Select who received the payment for settlement accounting."
    val ownerLabel: String = if (isMarathi) "मालक" else "Owner"
    val partnerLabel: String = if (isMarathi) "भागीदार" else "Partner"
    val balanceDueLabel: String = if (isMarathi) "बाकी येणे रक्कम (₹)" else "Pending Balance (₹)"
    val saveSaleButton: String = if (isMarathi) "माल विक्री नोंदवा" else "Record Sale & Income"
    val saleSavedSuccess: String = if (isMarathi) "शेतमाल विक्री व उत्पन्न यशस्वीरित्या नोंदवले!" else "Produce sale recorded successfully!"
    val noHarvestsYet: String = if (isMarathi) "अद्याप कोणतीही काढणी नोंदवलेली नाही." else "No harvest records logged yet."
    val noLotsYet: String = if (isMarathi) "विक्रीसाठी साठा उपलब्ध नाही." else "No produce stock available."
    val noBuyersYet: String = if (isMarathi) "अद्याप कोणतेही व्यापारी जोडलेले नाहीत." else "No buyers registered yet."
    val noSalesYet: String = if (isMarathi) "अद्याप कोणतीही शेतमाल विक्री नोंदवलेली नाही." else "No produce sales recorded yet."
    val irrigationTitle: String = if (isMarathi) "पाणी व सिंचन व्यवस्थापन" else "Irrigation & Watering"
    val tabLogIrrigation: String = if (isMarathi) "+ सिंचन नोंद" else "+ Log Irrigation"
    val tabIrrigationLogs: String = if (isMarathi) "सिंचन नोंदी (इतिहास)" else "Irrigation Logs"
    val irrigationFarmPrompt: String = if (isMarathi) "शेताची निवड करा" else "Select Farm"
    val irrigationPlotPrompt: String = if (isMarathi) "प्लॉट / तुकडा निवडा (ऐच्छिक)" else "Select Plot (Optional)"
    val irrigationCropPrompt: String = if (isMarathi) "पीक निवडा (ऐच्छिक)" else "Select Crop (Optional)"
    val irrigationMethodLabel: String = if (isMarathi) "सिंचन पद्धत" else "Irrigation Method"
    val irrigationWaterSourceLabel: String = if (isMarathi) "पाण्याचा स्रोत" else "Water Source"
    val irrigationDurationLabel: String = if (isMarathi) "सिंचनाचा कालावधी" else "Duration"
    val irrigationDurationUnitLabel: String = if (isMarathi) "कालावधी एकक" else "Duration Unit"
    val waterQuantityOptionalLabel: String = if (isMarathi) "पाण्याचे प्रमाण (ऐच्छिक)" else "Water Quantity (Optional)"
    val waterQuantityUnitLabel: String = if (isMarathi) "प्रमाण एकक" else "Quantity Unit"
    val isQuantityMeasuredLabel: String = if (isMarathi) "पाण्याचे प्रत्यक्ष मोजमाप केले आहे का?" else "Water quantity was actually measured"
    val pumpEquipmentLabel: String = if (isMarathi) "पंप / मोटार / उपकरण (ऐच्छिक)" else "Pump / Equipment (Optional)"
    val pumpEquipmentHint: String = if (isMarathi) "उदा. ५ एचपी सबमर्सिबल, किर्लोस्कर मोटार" else "e.g. 5 HP Submersible, Kirloskar Motor"
    val irrigationCostLabel: String = if (isMarathi) "सिंचन खर्च (वीज/डिझेल/मजुरी ₹)" else "Irrigation Cost (Electricity/Diesel/Labour ₹)"
    val irrigationCostHint: String = if (isMarathi) "उदा. ४५०" else "e.g. 450"
    val irrigationCostPayerLabel: String = if (isMarathi) "खर्च भरणार कोण?" else "Payer of Expense"
    val autoExpenseIrrigationSwitch: String = if (isMarathi) "हा खर्च आपोआप शेती खर्चात जोडा (Auto-Expense Link)" else "Auto-link this cost to Farm Expenses"
    val irrigationNotesLabel: String = if (isMarathi) "नोंदी / शेरा (ऐच्छिक)" else "Notes / Log (Optional)"
    val irrigationNotesHint: String = if (isMarathi) "उदा. पेरणीनंतरचे तिसरे पाणी, संध्याकाळची पाळी" else "e.g. 3rd watering after sowing, evening slot"
    val saveIrrigationButton: String = if (isMarathi) "सिंचन नोंद जतन करा" else "Save Irrigation Log"
    val irrigationSavedSuccess: String = if (isMarathi) "सिंचन नोंद यशस्वीरित्या जतन झाली!" else "Irrigation record saved successfully!"
    val noIrrigationYet: String = if (isMarathi) "अद्याप कोणतीही सिंचन नोंद नाही." else "No irrigation records logged yet."
    val measuredBadge: String = if (isMarathi) "प्रत्यक्ष मोजलेले" else "Measured"
    val estimatedBadge: String = if (isMarathi) "अंदाजित" else "Estimated"
    val filterByFarm: String = if (isMarathi) "शेतानुसार निवडा" else "Filter by Farm"
    val filterByPlot: String = if (isMarathi) "प्लॉटनुसार निवडा" else "Filter by Plot"
    val filterByCrop: String = if (isMarathi) "पिकानुसार निवडा" else "Filter by Crop"
    val allFarms: String = if (isMarathi) "सर्व शेती" else "All Farms"
    val allPlots: String = if (isMarathi) "सर्व प्लॉट्स" else "All Plots"
    val allCrops: String = if (isMarathi) "सर्व पिके" else "All Crops"
    val farmPlanning: FarmPlanningStrings = if (isMarathi) MarathiFarmPlanningStrings else EnglishFarmPlanningStrings

    val tabFarms: String get() = farmPlanning.tabFarms
    val tabPlots: String get() = farmPlanning.tabPlots
    val tabSessions: String get() = farmPlanning.tabSessions
    val createFarmFlowTitle: String get() = farmPlanning.createFarmFlowTitle
    val stepFarmInfo: String get() = farmPlanning.stepFarmInfo
    val stepPlotSetup: String get() = farmPlanning.stepPlotSetup
    val stepCropPlanning: String get() = farmPlanning.stepCropPlanning
    val stepReview: String get() = farmPlanning.stepReview
    val areaUnitLabel: String get() = farmPlanning.areaUnitLabel
    val managementTypeLabel: String get() = farmPlanning.managementTypeLabel
    val ownerManaged: String get() = farmPlanning.ownerManaged
    val partnerManaged: String get() = farmPlanning.partnerManaged
    val locationLabel: String get() = farmPlanning.locationLabel
    val plotsCountOptional: String get() = farmPlanning.plotsCountOptional
    val notesLabel: String get() = farmPlanning.notesLabel
    val nextButton: String get() = farmPlanning.nextButton
    val backButton: String get() = farmPlanning.backButton
    val addPlotButton: String get() = farmPlanning.addPlotButton
    val plotNameLabel: String get() = farmPlanning.plotNameLabel
    val plotAreaLabel: String get() = farmPlanning.plotAreaLabel
    val configuredPlotArea: String get() = farmPlanning.configuredPlotArea
    val remainingFarmArea: String get() = farmPlanning.remainingFarmArea
    val skipPlotsManageAsWhole: String get() = farmPlanning.skipPlotsManageAsWhole
    val sessionNameLabel: String get() = farmPlanning.sessionNameLabel
    val seasonLabel: String get() = farmPlanning.seasonLabel
    val cropModeLabel: String get() = farmPlanning.cropModeLabel
    val singleCropMode: String get() = farmPlanning.singleCropMode
    val intercropMode: String get() = farmPlanning.intercropMode
    val intercropRatioLabel: String get() = farmPlanning.intercropRatioLabel
    val mainCropLabel: String get() = farmPlanning.mainCropLabel
    val intercropLabel: String get() = farmPlanning.intercropLabel
    val expectedDurationLabel: String get() = farmPlanning.expectedDurationLabel
    val expectedHarvestLabel: String get() = farmPlanning.expectedHarvestLabel
    val actualHarvestLabel: String get() = farmPlanning.actualHarvestLabel
    val recalculateSuggested: String get() = farmPlanning.recalculateSuggested
    val archiveFarmConfirm: String get() = farmPlanning.archiveFarmConfirm
    val archiveFarmWarning: String get() = farmPlanning.archiveFarmWarning
    val archivePlotConfirm: String get() = farmPlanning.archivePlotConfirm
    val noFarmsYet: String get() = farmPlanning.noFarmsYet
    val addFirstFarm: String get() = farmPlanning.addFirstFarm
    val farmCreatedSuccess: String get() = farmPlanning.farmCreatedSuccess
    val plotAddedSuccess: String get() = farmPlanning.plotAddedSuccess
    val sessionCreatedSuccess: String get() = farmPlanning.sessionCreatedSuccess
}

val MarathiStrings = AppStrings(isMarathi = true)
val EnglishStrings = AppStrings(isMarathi = false)

val LocalAppStrings = androidx.compose.runtime.staticCompositionLocalOf<AppStrings> { EnglishStrings }

fun getAppStrings(language: AppLanguage): AppStrings {
    return when (language) {
        AppLanguage.MARATHI -> MarathiStrings
        AppLanguage.ENGLISH -> EnglishStrings
    }
}
