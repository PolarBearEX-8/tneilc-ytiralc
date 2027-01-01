# Clarity Client 26.4 — Source Recovery

## EZ decompiled and refactor by Xi Jinping API GPT 6.1 Sol xHigh
### Total work 51m 53s Total Api usage 6.46 US$

โปรเจกต์ Fabric ที่จัดระเบียบและแก้ Java source ที่กู้คืนจากโฟลเดอร์ข้างเคียง
ให้คอมไพล์เป็น `clarity-26.4.jar` ได้ โดยไม่ใช้ bytecode ของ Clarity เดิมมาแทรกแบบ Hybrid
ไฟล์ต้นฉบับใน `../clarity-recovery` ไม่ถูกแก้ไข

## Environment

| Component | Version |
| --- | --- |
| Java JDK | 25 |
| Minecraft | 26.4 |
| Fabric Loader | 0.20.0 |
| Fabric API | 0.169.4+26.4 |
| Fabric Loom | 1.20.2 |
| Gradle Wrapper | 9.9.3 |
| NanoVG | LWJGL 3.4.3 |

เวอร์ชันที่ใช้จริงถูก pin ใน `gradle.properties` และ `build.gradle`
Loader 0.19.5 ตาม metadata เดิมใช้กับ Fabric API ชุดนี้ไม่ได้ จึงปรับเป็น 0.20.0
ตั้ง `JAVA_HOME` ให้ชี้ไป JDK 25 และให้ `java -version` แสดง Java 25
การ build/run ครั้งแรกต้องใช้อินเทอร์เน็ตเพื่อดาวน์โหลด dependencies และ Minecraft assets

## โครงสร้าง Source

```text
src/
  main/
    java/dev/clarity/
      Clarity.java              Client initialization / module registration
      ClarityPreLaunch.java     Platform initialization
      modules/                  ModuleBase, ModuleRegistry และโมดูลตามหมวด
      event/                    Frame / packet / movement events
      clickgui/                 ClickGUI, themes และ animations
      render/                   OpenGL pipelines / effects
      nvg/                      NanoVG drawing / HUD
      hud/                      HUD components
      config/                   Settings / persistence / migration
      keybind/                  Key bindings
      mixin/                    Minecraft integration
      script/                   Luau script integration
      dev/                      Opt-in runtime smoke test
    resources/                  Fabric metadata, mixins, assets และ natives เดิม
  vendor/java/need/clarity/
    agent/                      Loader-facing compatibility / service integration
    lib/luau/                   Native Luau bindings
gradle/verification.gradle      ตรวจ JAR เทียบผล compile และ resources
tools/                          เครื่องมือและบันทึกการกู้คืน source
```

Client code ใช้ package `dev.clarity` และโครงสร้าง Gradle มาตรฐาน `src/main/java/dev/...`
ส่วน `need.clarity.lib.luau` และ `need.clarity.agent` คง package เดิมไว้เพื่อรักษา native/loader interfaces
ไม่ควร rename สองส่วนนี้โดยเปลี่ยนชื่อโฟลเดอร์อย่างเดียว

LWJGL และ ASM ใช้ dependencies แทน source bindings/stubs ที่ติดมากับผล decompile
NanoVG ใช้ Java bindings และ native JARs เวอร์ชันตรงกันทั้ง Windows, Linux และ macOS (x64/ARM64)
Native/hash metadata ของ LWJGL เดิมยังเก็บไว้เป็นหลักฐานใน source resources แต่ไม่บรรจุซ้ำใน output
Luau ยังใช้ native binaries เดิม: การ build นี้คอมไพล์ Java ทั้งโปรเจกต์ ไม่ใช่การ build native libraries จาก C/C++

## Build และ Run บน Windows

เปิด PowerShell ที่โฟลเดอร์นี้:

```powershell
.\gradlew.bat clean build
.\gradlew.bat fabricRun
```

- Output mod: `build/libs/clarity-26.4.jar`
- Source archive: `build/libs/clarity-26.4-sources.jar`
- Game directory และ configs: `run/` (ไม่แตะ instance Minecraft ส่วนตัว)
- `fabricRun` โหลด JAR ที่ build จริงพร้อม Fabric API ไม่ใช่คลาส loose จาก IDE
- ใช้ Right Shift เปิด ClickGUI; ค่าปุ่มที่ปรับไว้ใน config อาจต่างจากค่าเริ่มต้น
- `fabricRun` ปกติไม่ปิดเกมอัตโนมัติ

หากติดตั้งใน launcher เอง ให้ใช้ mod JAR คู่กับ Fabric API เวอร์ชันข้างต้น
ใน Minecraft 26.4 / Fabric Loader 0.20.0 / Java 25
ไม่ต้องติดตั้ง `-sources.jar` และไม่ต้องนำ Clarity JAR เดิมมาใส่ซ้ำ

## ตรวจสอบอัตโนมัติ

```powershell
.\gradlew.bat verifyArtifact
.\gradlew.bat fabricRun -PsmokeTest
.\gradlew.bat clean build fabricRun -PsmokeTest
```

`verifyArtifact` เป็นส่วนหนึ่งของ `build` และทำก่อน `fabricRun`:

- เทียบรายการและ bytes ของทุก project class ใน JAR กับผล compile จาก source ปัจจุบัน
- ตรวจ resources, Fabric entrypoints, mixins และ nested dependencies
- เขียนผลและ SHA-256 ที่ `build/reports/verification.json`
- Dependencies ภายนอกที่ Loom bundle เป็น nested JARs ไม่ใช่ bytecode ของ Clarity เดิม

`-PsmokeTest` เปิดหน้าต่างเกมจริงและปิดอัตโนมัติหลังตรวจผ่าน:

- ไปถึง main menu โดยไม่มี Clarity renderer failure
- ลงทะเบียนโมดูลสำเร็จและเปิด Clarity ClickGUI
- วาด ClickGUI สำเร็จอย่างน้อย 20 เฟรม โดยคงหน้าจอไว้ 100 client ticks
- โหลด native Luau, compile และ execute `return 6 * 7` ได้ค่า 42
- ตรวจ SDL-to-GLFW mapping ของ Right Shift
- ตรวจว่าคลาส Client มาจาก `build/libs/clarity-26.4.jar` จริง
- เขียน `run/smoke-test.json` และให้ Gradle ตรวจผลใหม่ทุกครั้ง; รายงานเก่าถูกลบก่อนเริ่ม

หากเกมออกก่อนเขียนผลหรือผลไม่ครบ task จะ fail ไม่ถือว่า process เปิดแล้วออกคือทดสอบผ่าน
Smoke test ไม่มีผลเมื่อรันปกติโดยไม่ระบุ property

## ผลตรวจจริง — 2 มกราคม 2027

คำสั่งที่ผ่าน: `.\gradlew.bat clean build fabricRun -PsmokeTest`

| รายการ | ผล |
| --- | --- |
| Java source ที่คอมไพล์ | 980 ไฟล์ |
| Project classes ที่ตรวจ bytes ตรงผล compile | 1,852 คลาส |
| Resources ที่บรรจุและตรวจเทียบ | 886 ไฟล์ |
| Third-party nested JARs | 7 ไฟล์ (NanoVG + natives) |
| โมดูลที่ลงทะเบียนใน client จริง | 192 โมดูล |
| ClickGUI ที่ render สำเร็จในรอบสุดท้าย | 282 เฟรม |
| Native Luau / keyboard mapping | ผ่าน |
| Gradle build + Fabric runtime verification | ผ่าน |

หลักฐานล่าสุดอยู่ใน `build/reports/verification.json`, `run/smoke-test.json`
และ `logs/validation-final.log`; เป็นผล smoke test ไม่ใช่การรับรองทุกฟีเจอร์

## ขอบเขตและข้อจำกัด

- ผล build/runtime ที่ได้เป็นของ Java source ที่แก้ไขแล้ว ไม่ยืนยันว่าเหมือนต้นฉบับทุกพฤติกรรม
- การเปิดเมนู/ClickGUI และทดสอบ Luau ไม่ใช่การทดสอบทั้ง 192 โมดูลในโลกเกมหรือ multiplayer
- ทดสอบ native runtime บน Windows x64 เท่านั้น; ยังไม่ยืนยัน Linux/macOS/ARM64
- Dev run ไม่มี Microsoft account token จึงอาจมี 401/Realms authentication errors ใน log
- Clarity presence/cloud บางส่วนต้องใช้ licence session ของ loader เดิม; ไม่ได้ข้ามระบบยืนยันสิทธิ์
- Resource เดิม `models/bacon/Handle1_diff.png` และ `models/bacon/Bacon1_diff.png`
  มีชื่อที่ Minecraft resource loader ไม่ยอมรับและถูก ignore; ไม่ขัดขวาง smoke test
- ยังมี compile warnings จาก Unsafe, Applet ที่เลิกใช้ และ unchecked generics ของ source ที่กู้คืน
- Metadata/เครดิตและ resources ของต้นฉบับยังคงไว้; งานนี้ไม่ได้ตรวจรับรองสิทธิ์เผยแพร่ของ upstream

## เครื่องมือ Recovery

`tools/import_sources.py` ใช้ย้าย source ครั้งแรกเท่านั้น: ห้ามรันทับโปรเจกต์นี้
เพราะจะเขียนทับ runtime fixes และ metadata ปัจจุบัน
`manual_recovery*.py` เป็นรายการแก้แบบครั้งเดียว ไม่ใช่ขั้นตอน build ปกติ
`RecoverTypes.java`, `RecoverNames.java`, `NormalizeImports.java` และ `recovery_patch.py`
เป็นเครื่องมือช่วยตรวจและสร้าง patch จาก javac AST ระหว่าง recovery ไม่จำเป็นสำหรับการพัฒนาต่อ
การอนุมาน generic types ยังต้องตรวจด้วยคน โดยเฉพาะ maps ที่ตั้งใจเก็บค่าหลายชนิด
