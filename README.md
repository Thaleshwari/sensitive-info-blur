# Sensitive Info Blur

A Java Swing application that uses **Tesseract OCR (via Tess4J)** to detect and blur sensitive information (like emails, IP addresses, and passwords) during screen sharing in Zoom meetings.

## ✨ Features
- Real‑time screen capture using `java.awt.Robot`.
- OCR text recognition powered by **Tess4J**.
- Detects sensitive patterns:
  - Email addresses
  - IPv4 addresses
  - Passwords / API keys
- Applies a blur filter over detected regions.
- System tray icon to **enable/disable blur** manually.
- Lightweight overlay window that runs on top of your desktop.

## 🛠️ Requirements
- Java 8 or later
- Maven
- [Tesseract OCR](https://github.com/tesseract-ocr/tesseract) installed  
  Make sure `eng.traineddata` exists in: C:/Program Files/Tesseract-OCR/tessdata

## 🚀 Build & Run
Clone the repository:
```bash
git clone https://github.com/your-username/sensitive-info-blur.git
cd sensitive-info-blur

sensitive-info-blur/
 ├── src/main/java/com/example/Redactor.java   # Main application
 ├── pom.xml                                  # Maven build file
 └── README.md                                # Project documentation
