# 浅间急行 · Asama Packs 1.2.0

## 简体中文

**升级到 1.2.0**　退出游戏和旧版管理器，移走 mods 里的旧版 AsamaPacks JAR，再把解压出的新版 JAR 和 AsamaPacks.cmd 一起放进 mods，替换旧 CMD。保留游戏目录的 asama-packs 文件夹，订阅和语言设置会继续生效。请勿把整个安装 ZIP 放进 mods。

1.1.0 新增隐藏语言。在标题里藏着一个小机关。解锁记录保存在当前游戏实例的 asama-packs/settings.properties，更新 JAR 时请保留该文件。

适用 Minecraft Java 1.20.1、Fabric、Java 17 或更高版本。打开 PCL 的版本文件夹，把 JAR 和 Windows 辅助启动文件 AsamaPacks.cmd 放进该实例的 mods。先用 PCL 启动过一次，确保已有 options.txt。游戏只需要 JAR，不需要换启动器或替换 JRT。管理界面会向上查找 .minecraft/libraries 中的 Gson 2.10。

双击 mods 里的 AsamaPacks.cmd 或用 Java 打开同目录的 JAR。新装默认使用 MakotoE233-falco/Asama-Packs（旧版保存过的空白配置需要手动填入）。确认仓库后，点“刷新列表”，确认来源后勾选想订阅的车包，点“保存选择”。更换仓库会清空勾选，请重新选择。新用户默认不订阅任何车包。点某行可阅读原文更新日志，右上角可切换语言。保存后，下次启动时启用。勾选期间，即使在游戏里手动关闭该车包，下一次也会再次启用。取消订阅仅停止管理。

联网不畅时，点“离线目录”，将可信 ZIP 直接放进去，可同时放同名 .release.txt（替换 .zip，UTF-8），然后刷新、勾选并保存。仓库可留空。离线和网络共用订阅列表，取数字版本最高者；同版优先本机项目、离线目录，再到 GitHub。已装同版不覆盖。请勿将不同作品改成同一个车包名。若有同名同版本的多个 ZIP，请先自行确认并移走重复项。

每次启动只处理勾选的车包。旧版从 resourcepacks 移至 asama-packs/backup/时间戳，原 options.txt 一并备份。确认新版可用后可自行清理备份节省空间。恢复时先关游戏、取消相关订阅、移出新版，把备份 ZIP 放回 resourcepacks，再在游戏里启用旧版。只有确认可以覆盖后来改过的其他设置时才还原整个 options.txt。更新记录见 asama-packs/update.log，设置见 settings.properties。远端列表缓存 5 分钟，点刷新可立即重新请求。网络失败不会移除仅有的可用包。新文件须含 pack.mcmeta 和 assets/，单包上限 512 MiB。不要订阅来历不明的车包，JRT 资源包可含脚本。

### 在更新器里上传车包

普通订阅者无需登录。发布者请先用自己的 GitHub 账号接受仓库协作邀请。首次授权可能需要浏览器。启动游戏不会触发上传。

1. 双击 `AsamaPacks.cmd`，确认仓库为 `MakotoE233-falco/Asama-Packs`，点 **上传车包 → 选择 ZIP**。一次发布一个允许公开分发的成品。无需另传日志文件。
2. 使用 `[MTR]Train_Name_v1.2.3.zip` 或 `JRT_Train_Name_v1.0.zip` 这样的文件名。车型名以英文字母或数字开头，可包含下划线和短横线。沿用原平台、车型名，递增版本号（2 到 4 段数字）。方括号前缀发布时自动转成 `MTR_` 或 `JRT_`，本地原件不变。ZIP 上限 512 MiB，根目录要有 `pack.mcmeta` 和 `assets/`。
3. 调整自动生成的标题，填写可选的 Markdown 更新日志。写清玩家能看到的变化、操作方法或兼容性限制。不要包含私人路径、令牌、测试文件或未获许可的素材。
4. 优先选 **本机 Git 凭证**，使用本机 Git 已保存的 github.com 登录。没有已保存的登录可选 **临时 GitHub 令牌**，使用本人有发布权限的令牌。程序不保存手输令牌，切勿使用账号密码、借用或分享令牌。个人仓库协作者使用经典令牌时，`public_repo` 涵盖多个公开仓库，请设置短有效期并在用完后撤销。参阅 [GitHub 令牌说明](https://docs.github.com/en/authentication/keeping-your-account-and-data-secure/managing-your-personal-access-tokens)。
5. 点 **检查并预览**，核对账号、版本、附件名和日志。返回修改不会上传。点 **确认公开发布** 后，程序才会建草稿、上传 ZIP、核对 SHA-256 并公开。成功后可复制发布链接，关闭窗口会刷新列表。

若网络中断，先刷新列表查看是否已经发布。重试时选同一个 ZIP 并保持标题、日志不变。程序可复用本人内容匹配的空草稿或附件校验通过的草稿。遇到草稿冲突或附件校验失败，请让仓库维护者核对，不要直接改版本号重发。

## English

Version 1.1.0 adds a hidden language. The title holds a clue. Keep asama-packs/settings.properties when upgrading to retain your unlock in this instance.

Minecraft Java 1.20.1, Fabric, Java 17+. Run the game once. Put the JAR and optional Windows CMD in the instance's mods folder. Open the JAR there with Java or double-click the CMD. The manager looks for Gson 2.10 in the launcher's libraries folder above the instance. Select English at the top right. Use the default MakotoE233-falco/Asama-Packs or enter a public owner/repo, refresh, check trusted packs and save. Changing repositories resets the selection. Select a row to read the original release notes. Unchecking keeps installed files. On the next launch the mod enables selected packs and moves superseded versions and a copy of options.txt into asama-packs/backup. Offline ZIPs go in asama-packs/inbox with optional matching .release.txt files. Packs can contain scripts. Trust every contributor before subscribing.

For 1.2.0, close Minecraft, remove the previous updater JAR and replace the CMD. Keep the asama-packs folder. After accepting the invitation to MakotoE233-falco/Asama-Packs, click **Upload pack** and select one ZIP, such as MTR_Example_v1.2.3.zip or JRT_Example_v1.2.zip (up to 512 MiB). Keep the name and increase the version. Edit the title and optional Markdown notes. Use your saved Git login or your own temporary token. Never share tokens. Review the account, version and permissions to distribute the contents before choosing **Publish publicly**. The updater verifies SHA-256 before publishing.

## 日本語

1.1.0 では隠し言語を追加しました。見出しに小さな仕掛けがあります。解放状態はインスタンスごとの asama-packs/settings.properties に保存されます。更新時にも残してください。

Minecraft Java 1.20.1、Fabric、Java 17 以上に対応します。初回起動後、対象インスタンスの mods に JAR と Windows 用の CMD を入れてください。そこで JAR を Java で開くか CMD をダブルクリックします。設定画面は上位の libraries から Gson 2.10 を読み込みます。右上で日本語を選び、既定の MakotoE233-falco/Asama-Packs を確認し、再読み込みし、信頼できるパックにチェックを入れて保存します。配信元の変更で選択はリセットされます。行を選ぶと更新履歴を原文で確認できます。次回起動時に選択したパックを有効にし、旧版と options.txt のコピーを asama-packs/backup に保存します。解除しても導入済みのパックは残ります。オフラインの場合は asama-packs/inbox に ZIP と任意の同名 .release.txt を入れてください。スクリプトを含む場合があるので、配信者を確認してください。

1.2.0 への更新時はゲームを終了し、旧版の JAR を外して CMD も差し替えてください。asama-packs フォルダーは残します。配信者は MakotoE233-falco/Asama-Packs への招待を承認し、**車両パックを公開** から ZIP を一つ選びます。ファイル名は MTR_Example_v1.2.3.zip または JRT_Example_v1.2.zip の形式で、上限は 512 MiB です。車種名を変えずに版番号を上げてください。タイトルと任意の更新履歴を入力し、保存済みの Git 認証か自分の一時トークンを使います。トークンは共有しないでください。アカウント、版番号、再配布の許可を確認してから **公開する** を選びます。公開前に SHA-256 を照合します。
