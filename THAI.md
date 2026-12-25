# DOSwriter Thai Phase 3

Based on traveler0112/DOSwriter-Code-TH c4875ab3cf2e37b2c2f035563d6a7a0d770c5b76. Noncommercial use under LICENSE.txt.

เปิดแอปครั้งแรกใช้เมนูไทย แตะแถบสถานะด้านล่างหรือกด Alt-S แล้วเลือก ภาษา / Language เลือก ไทย หรือ English แอปจะจำค่าที่เลือกไว้ หากรายการอยู่เลยขอบจอให้ปัดขึ้นในกรอบเมนู
ในภาษาไทยให้เลือก ตั้งค่า → คุณสมบัติขั้นสูง → แป้นพิมพ์เสมือน → แป้นพิมพ์ Android (ไทย / Gboard) แล้วเลือกภาษาไทยที่แป้นพิมพ์
คู่มือภาษาไทยใน assets/th เป็นฉบับย่อ ครอบคลุมหัวข้อวิธีใช้ 36 หัวข้อ คงรูปผังแป้นพิมพ์เดิม ตัวอย่างเอกสาร และชื่อฟอนต์เดิมไว้
โค้ดคำแปลอยู่ใน UiText.kt ส่วนตัวแปร @0 และ @1 เป็นช่องแทรกข้อมูลในข้อความ ไม่แปลเนื้อหาเอกสารตามภาษาเมนู

เมื่อใช้เมนูภาษาอังกฤษ เปิดเอกสารข้อความธรรมดา เลือก SETTINGS → Advanced Features → Virtual Keyboard → Android keyboard (Thai / Gboard) แล้วแตะพื้นที่พิมพ์ เลือกภาษาไทยในคีย์บอร์ด Android หากต้องการใช้แป้น DOS ให้เลือก Virtual keyboard ON ในเมนูเดิม

ลองพิมพ์ “น้ำผึ้ง ผู้ใหญ่ กุ้ง ปี่ DOS 123” แล้วลองเลื่อนเคอร์เซอร์ ลบวรรณยุกต์ บันทึกและเปิดใหม่
ระบบแบ่งคำใช้ BreakIterator ภาษาไทยในเครื่อง ไม่เพิ่มช่องว่างในเอกสาร ตัวเลขและคำภาษาอังกฤษนับรวมด้วย แต่ไม่รวมเครื่องหมายวรรคตอนเดี่ยว จำนวนคำอาจต่างกันตามรุ่นระบบปฏิบัติการ

กดแถบสถานะค้างเพื่อเปิดเมนูแก้ไข ค้นหาด้วย Ctrl-F หรือแทนที่ด้วย Ctrl-R เปลี่ยนช่องด้วย Tab หรือแตะช่อง
การค้นหาแยกวรรณยุกต์ รองรับสระอำทั้งแบบประกอบและแยก กด Enter เพื่อเลือกจุดแรก กดซ้ำเพื่อแทนที่ Alt-A แทนที่ทุกจุดในเอกสารปัจจุบัน ปิดหน้าต่างแล้ว Ctrl-Z เพื่อเลิกทำครั้งเดียว

Alt-P เปิดเมนูเผยแพร่ บนจอสัมผัสแตะแถบสถานะแล้วปัดขวาในเมนูตั้งค่า เลือกมาตรฐาน A4, ต้นฉบับตามขนาดกระดาษ หรือหนังสือเล่มเล็ก 8 ช่อง
หากเปิดการย่อย่อหน้า เลือกข้อความครบทุกประโยคเพื่อส่งออกเอกสารเต็ม หรือเลือกฉบับย่อเพื่อพิมพ์ตามตัวอย่าง
หนังสือเล่มเล็กที่ยาวเกินหนึ่งแผ่นจะต่อในช่องเดิมที่แผ่นถัดไป

Build with JDK 21, Android SDK 35 and Build Tools 36.0.0

    gradlew.bat -PthaiPreview :app:assembleDebug :app:testDebugUnitTest

Preview package com.example.doswriter.thaipreview installs separately. No signing keys included.
Tests cover editor buffer, UTF-8, Android input composition, draw calls and hit testing via Robolectric. Actual glyph positions and device keyboards require hardware validation.

Thai fonts are static default instances of Noto Sans Thai and Noto Serif Thai from Google Fonts (ofl/notosansthai and ofl/notoserifthai). OFL notices are in app/src/main/assets/fonts.

Device PDF round-trip test (requires Android): gradlew.bat -PthaiPreview :app:connectedDebugAndroidTest
