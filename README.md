# AsamaPacksUpdater

浅间急行 Minecraft MTR / JRT 车包自动更新器 · Fabric 1.20.1

Asama Packs 是 Minecraft Java 1.20.1 的 Fabric 客户端模组，启动游戏时只更新你订阅的车辆资源包。设置界面支持简体中文、English 和日本語。1.1.0 还在标题里藏了一个语言彩蛋。

[下载更新器 v1.2.0](https://github.com/MakotoE233-falco/Asama-Packs/releases/download/updater-v1.2.0/AsamaPacks-Fabric-1.20.1.zip) · [更新日志](https://github.com/MakotoE233-falco/Asama-Packs/releases/tag/updater-v1.2.0) · [安装指南 / English / 日本語](distribution/README.md) · [MIT 许可](LICENSE)

## 安装与订阅

1. 下载并解压 [Asama Packs v1.2.0 安装包](https://github.com/MakotoE233-falco/Asama-Packs/releases/download/updater-v1.2.0/AsamaPacks-Fabric-1.20.1.zip)。将其中的 JAR 和可选的 Windows CMD 放入目标实例的 `mods`，升级时移走旧版更新器。需要 Java 17 或更高版本。新实例先启动一次游戏生成 `options.txt`。
2. 双击 `AsamaPacks.cmd` 或在 mods 中用 Java 打开 JAR。默认仓库是 `MakotoE233-falco/Asama-Packs`。从旧版升级时，若原来保存的地址为空，请手动填入。
3. 刷新列表，勾选车型并保存。新用户默认全部未选中。下次启动会自动启用已订阅的车包。取消订阅会保留已经安装的版本。
4. 网络不稳定时，可把可信的车包 ZIP 放入 `asama-packs/inbox`，在设置界面刷新、勾选和保存。不要解压车包。

更新器不需要 GitHub 密码。它使用公开的 Releases API，读取最近 500 条发布记录中的正式版，缓存 5 分钟。请只订阅信任的来源。JRT 包可能包含脚本，校验值只能核对附件内容，无法保证作者可信。

## 给车包作者

从 1.2.0 起，协作者可在设置窗口点 **上传车包**，选择一个 ZIP，填写标题和更新日志，核对 GitHub 账号和版本后确认公开。使用本机 Git 登录或临时令牌。详见[安装与上传指南](distribution/README.md)。仅支持向默认车包仓库发布。普通订阅者无需授权。

只上传确认可以公开分享的成品。请勿上传明确要求保密的版本、未经许可的录音、个人游戏目录或配置。附件大小上限为 512 MiB。需要 GitHub 提供 SHA-256 摘要。本仓库维护更新器源码。请在 [Asama-Packs](https://github.com/MakotoE233-falco/Asama-Packs) 发布车包，以便订阅者获取更新。

## 工作原理

- `UploadDialog` 和 `Publisher` 处理手动发布。确认后创建草稿，核对附件和 SHA-256，再公开并回读。默认构建使用模拟接口测试发布，不访问账号或写入 GitHub。
- `PreLaunch` 在 Fabric 客户端启动阶段运行。没有订阅或缺少游戏配置时跳过。
- `Catalog` 按平台和车型匹配版本，合并本机项目、离线目录与 GitHub 的附件。相同版本优先本机，已安装同版不覆盖。
- `Update` 校验下载长度、SHA-256、ZIP 结构和 CRC，保留其他资源包的相对顺序。修改配置前备份原文件，再将被替换的版本移至 `asama-packs/backup`。恢复方法见安装指南。
- `Start` 与 `Manager` 提供独立设置界面，使用启动器上级目录的 Gson 2.10。个别使用自定义库目录的启动器可能无法打开管理界面。

## 从源码构建

需要 Python 3.9+、JDK 17+ 和已经安装 Fabric Loader 0.18.4 的 Minecraft 1.20.1。把 JDK 放在 PATH 中或设置 JAVA_HOME。将命令中的目录替换为包含 libraries 的 Minecraft 根目录。

```sh
python build.py --minecraft "/path/to/.minecraft"
```

构建脚本只读取本机 Gson 2.10 和 Fabric Loader 0.18.4，不打包 Minecraft 或这些库。默认在临时目录运行离线测试，在 `build/` 输出 JAR 和分发 ZIP。可选参数 `--network` 还会访问默认仓库 API，并通过 GitHub CLI 项目的公开校验文件测试附件下载。测试不会写入真实游戏实例。

如需测试隐藏语言的交互和持久化，可在有桌面环境的电脑上加上 `--ui`。测试使用临时配置，不会解锁真实实例。

## 许可范围

MIT 许可适用于更新器源码、构建脚本、测试和配套说明。单独发布的车包、美术、字体、录音及第三方依赖各自遵循对应授权，不属于本仓库的 MIT 授权范围。
