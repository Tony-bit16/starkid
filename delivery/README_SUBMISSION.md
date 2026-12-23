# 提交包清单

最终提交两份压缩包（由 `delivery/pack_submission.py` 生成，桌面副本同名）：

| 压缩包 | 内容 | 用途 |
|---|---|---|
| `冰箱管家_基础版_谢坤_202405100130.zip` | 主 App（单 App） | 基础版提交 |
| `冰箱管家_增强版_谢坤_202405100130.zip` | 主 App + 伴生看板（双 App） | 增强版提交 |

两份压缩包都会在学院存档中保留。

## 压缩包内容

两份压缩包均包含以下公共材料：

```
├─ 开发文档/
│  ├─ 冰箱管家_开发文档.docx          开发文档正文（按课程模板十章）
│  ├─ 冰箱管家_开发文档.pdf           开发文档 PDF（最终提交格式）
│  ├─ 冰箱管家_代码问答卷.docx        代码问答卷（三项简要回答）
│  ├─ GIT_LOG_APPENDIX.md             Git 提交记录附录（含里程碑映射）
│  └─ docs/*.md                       各章细化设计文档（需求/架构/数据模型/接口/MVVM/测试等 14 份）
├─ PPT/冰箱管家_答辩PPT.pptx          答辩 PPT
└─ 源代码/Fridge/                     可编译源码
```

两份压缩包的差异：

| 项目 | 基础版（主 App） | 增强版（主 App + 伴生看板） |
|---|---|---|
| APK | `APK/refrigerator_main-release.apk` | 两个 APK：`refrigerator_main-release.apk`、`dashboard_module-release.apk` |
| 录屏演示 | `录屏演示/demo_main.mp4`（主 App，约 34 MB） | `录屏演示/demo_main.mp4` + `录屏演示/demo_dashboard.mp4`（两段视频各一个文件，未拼接） |
| 源代码 | `core/` + `refrigerator_main/`（`settings.gradle.kts` 已去掉 `dashboard_module`） | `core/` + `refrigerator_main/` + `dashboard_module/` |

## 源码与仓库

- 远程仓库：https://github.com/Tony-bit16/starkid （main 分支）
- 同仓库分目录：`refrigerator_main/`（主 App）、`dashboard_module/`（伴生看板）、`core/`（共享库）
- 现场运行：Android Studio 打开即构建；或直装 APK/ 下对应 release 包（minSdk 24）
- 源码树已排除编译中间物（`build/`、`.gradle*` 等）与本机文件（`local.properties`、`.ssh/`、`.local/`、日志等）

## 联网功能

主 App 的「在线搜索」菜谱功能需要联网：搜索基于内置的 HowToCook 中文菜谱索引（68 道菜），查看菜谱详情时通过 jsDelivr CDN 拉取 Markdown 内容；其中 12 道热门菜谱内置了离线副本，断网时仍可查看详情，其余菜谱详情需联网。伴生看板通过签名权限的只读 ContentProvider 读取主 App 数据，不直接访问网络。

## 验收材料对照

| 学校要求 | 位置 |
|---|---|
| 源码 + Git 仓库地址 | 压缩包 `源代码/Fridge/`；仓库见上 |
| 开发文档（PDF） | `开发文档/冰箱管家_开发文档.pdf`（另附 docx 与 docs/ 明细） |
| 简要 PPT | `PPT/冰箱管家_答辩PPT.pptx` |
| 录屏演示 | 基础版：`录屏演示/demo_main.mp4`；增强版：再加 `录屏演示/demo_dashboard.mp4` |
| 代码问答卷 | `开发文档/冰箱管家_代码问答卷.docx` |

## 重新打包

```powershell
python D:\Fridge\delivery\pack_submission.py
```

脚本优先使用 `delivery/submission/` 下保留的录制视频，其次使用桌面上的 `主app.mp4` / `数据看板.mp4`，文档取 `delivery/` 下最新版本，源码取仓库当前工作区。生成后需把 `delivery/submission/` 下两份 ZIP 复制到桌面。
