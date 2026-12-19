# 提交包清单

最终提交两份压缩包（由 `delivery/pack_submission.py` 生成，桌面副本同名）：

- `冰箱管家_主App_谢坤_202405100130.zip` —— 提交《Android 移动终端应用开发技术》（2 学分）
- `冰箱管家_伴生看板_谢坤_202405100130.zip` —— 提交《移动互联网应用开发实战》（1 学分）

## 压缩包目录结构

```
├─ 开发文档/
│  ├─ 冰箱管家_开发文档.docx          开发文档正文（按课程模板十章）
│  ├─ 冰箱管家_开发文档.pdf           开发文档 PDF（最终提交格式）
│  ├─ 冰箱管家_代码问答卷.docx        代码问答卷（10 组项目问答 + 关键代码说明 + 已知问题 + 6 组补充问答）
│  ├─ GIT_LOG_APPENDIX.md             Git 提交记录附录（含里程碑映射）
│  └─ docs/*.md                       各章细化设计文档（需求/架构/数据模型/接口/MVVM/测试等 14 份）
├─ PPT/冰箱管家_答辩PPT.pptx          答辩 PPT（11 正页 + 3 备用页）
├─ 录屏演示/
│  ├─ demo_main.mp4                  主 App 演示（约 3 分钟，已带学号+姓名水印）
│  └─ demo_dashboard.mp4             伴生看板演示（约 3 分钟，已带学号+姓名水印）
├─ APK/
│  ├─ refrigerator_main-release.apk   主 App Release 包（debug keystore 签名，可直装）
│  └─ dashboard_module-release.apk    伴生看板 Release 包
└─ 源代码/Fridge/                     完整可编译源码（主 App + 看板 + 共享 core）
```

## 源码与仓库

- 远程仓库：https://github.com/Tony-bit16/starkid （main 分支）
- 同仓库分目录：`refrigerator_main/`（主 App）、`dashboard_module/`（伴生看板）、`core/`（共享库）
- 现场运行：Android Studio 打开即构建；或直装 APK/ 下两个 release 包（minSdk 24）

## 验收材料对照

| 学校要求 | 位置 |
|---|---|
| 源码 + Git 仓库地址 | 压缩包 `源代码/Fridge/`；仓库见上 |
| 开发文档（PDF） | `开发文档/冰箱管家_开发文档.pdf`（另附 docx 与 docs/ 明细） |
| 简要 PPT | `PPT/冰箱管家_答辩PPT.pptx` |
| 3 分钟录屏（双 App 各一段） | `录屏演示/demo_main.mp4`、`录屏演示/demo_dashboard.mp4` |
| 代码问答卷 | `开发文档/冰箱管家_代码问答卷.docx` |

## 重新打包

```powershell
python D:\Fridge\delivery\pack_submission.py
```

脚本默认使用桌面上的录制视频（`主app.mp4` / `数据看板.mp4`），文档取 `delivery/` 下最新版本，源码取仓库当前工作区。
