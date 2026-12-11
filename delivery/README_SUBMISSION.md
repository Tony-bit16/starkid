# 提交包清单（delivery/pack/）

> 打包时机：录屏完成后执行 `Compress-Archive -Path D:\Fridge\delivery\pack\* -DestinationPath D:\Fridge\delivery\冰箱管家_提交包.zip`
> 说明：pack/ 目录已加入 .gitignore（含 APK/录屏大文件），仅本机打包用；仓库内保留文档与生成脚本。

## 目录结构

```
pack/
├─ apk/
│  ├─ refrigerator_main-release.apk      主 App Release 测试包（debug keystore 签名，可直装）
│  └─ dashboard_module-release.apk       伴生看板 Release 测试包
├─ video/                                 录屏（主 App / 看板 各约 3 分钟，待录）
├─ ppt/冰箱管家_答辩PPT.pptx               答辩 PPT（11 正页 + 3 备用页）
├─ doc/冰箱管家_开发文档.docx             开发文档正文（八部分+附录，14 页）
├─ doc/冰箱管家_答辩问答卷.docx             问答卷（15 组问答 + 代码讲解清单 + 解释口径）
├─ doc/DELIVERY_DEV_DOC_OUTLINE.md         开发文档八部分大纲
├─ doc/DELIVERY_FEATURES_ISSUES_HIGHLIGHTS.md  功能清单/已知问题/亮点/答辩重点
├─ doc/DELIVERY_DEMO_SCRIPTS.md            录屏分镜脚本
├─ doc/GIT_LOG_APPENDIX.md                 Git 提交记录附录（20 次提交+里程碑映射）
└─ README_PACK.md                          本清单
```

## 源码与仓库

- 远程仓库：https://github.com/Tony-bit16/starkid （main 分支，HEAD=6487ecc 之后追加交付提交）
- 同仓库分目录：`refrigerator_main/`（主 App）、`dashboard_module/`（看板）、`core/`（共享库）
- 现场运行：Android Studio 打开即构建；或直装 pack/apk 双包（minSdk 24）

## 验收材料对照

| 学校要求 | 位置 |
|---|---|
| 源码 Git 仓库 | 上表远程地址，20 次提交贯穿全程 |
| APK | pack/apk/ |
| 录屏（双 App 各约 3 分钟） | pack/video/（按 doc/DELIVERY_DEMO_SCRIPTS.md 分镜） |
| 答辩 PPT | pack/ppt/ |
| 问答卷 | pack/doc/冰箱管家_答辩问答卷.docx |
| 开发文档 | pack/doc/冰箱管家_开发文档.docx 正文 + 大纲 + 仓库 docs/ 八份全文 |
