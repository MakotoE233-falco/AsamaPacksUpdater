# 浅间急行 · Asama Packs 1.1.0

## 简体中文

1.1.0 新增隐藏语言。在标题里藏着一个小机关。解锁记录保存在当前游戏实例的 asama-packs/settings.properties，更新 JAR 时请保留该文件。

适用 Minecraft Java 1.20.1、Fabric、Java 17 或更高版本。打开 PCL 的版本文件夹，把 JAR 和 Windows 辅助启动文件 AsamaPacks.cmd 放进该实例的 mods。先用 PCL 启动过一次，确保已有 options.txt。游戏只需要 JAR，不需要换启动器或替换 JRT。管理界面会向上查找 .minecraft/libraries 中的 Gson 2.10。

双击 mods 里的 AsamaPacks.cmd 或用 Java 打开同目录的 JAR。新装默认使用 MakotoE233-falco/Asama-Packs（旧版保存过的空白配置需要手动填入）。确认仓库后，点“刷新列表”，确认来源后勾选想订阅的车包，点“保存选择”。更换仓库会清空勾选，请重新选择。新用户默认不订阅任何车包。点某行可阅读原文更新日志，右上角可切换语言。保存后，下次启动时启用。勾选期间，即使在游戏里手动关闭该车包，下一次也会再次启用。取消订阅仅停止管理。

联网不畅时，点“离线目录”，将可信 ZIP 直接放进去，可同时放同名 .release.txt（替换 .zip，UTF-8），然后刷新、勾选并保存。仓库可留空。离线和网络共用订阅列表，取数字版本最高者；同版优先本机项目、离线目录，再到 GitHub。已装同版不覆盖。请勿将不同作品改成同一个车包名。若有同名同版本的多个 ZIP，请先自行确认并移走重复项。

每次启动只处理勾选的车包。旧版从 resourcepacks 移至 asama-packs/backup/时间戳，原 options.txt 一并备份。确认新版可用后可自行清理备份节省空间。恢复时先关游戏、取消相关订阅、移出新版，把备份 ZIP 放回 resourcepacks，再在游戏里启用旧版。只有确认可以覆盖后来改过的其他设置时才还原整个 options.txt。更新记录见 asama-packs/update.log，设置见 settings.properties。远端列表缓存 5 分钟，点刷新可立即重新请求。网络失败不会移除仅有的可用包。新文件须含 pack.mcmeta 和 assets/，单包上限 512 MiB。不要订阅来历不明的车包，JRT 资源包可含脚本。

### 协作发布

1. 打开 https://github.com/MakotoE233-falco/Asama-Packs 。只上传允许公开分发的资源。不要直接提交整个工作目录。
2. 在 Settings → Collaborators → Add people 邀请可信的发布者。下载者不需要写权限。所有有写权限的发布者都可能影响订阅者安装的内容。
3. 打开仓库的 Releases → Draft a new release。选择或创建唯一的标签，如 tobu30000-v1.9.9。标题自定，正文可选，写入此次更新的内容。将 ZIP 拖进附件区，等上传完毕，保持 Pre-release 未勾选，再点 Publish release。不要发布 .private 对应的 ZIP。每次改包必须提高文件名里的版本号。
4. 推荐附件名 MTR_Tobu_30000_series_v1.9.9.zip 或 JRT_Example_v1.0.zip（示例）。不要在 GitHub 附件名中使用空格或方括号。已有本地 [MTR]Tobu_30000_series_v1.9.8.zip 能与上述 MTR_ 形式匹配。车型名保持不变，版本为 2 到 4 段数字。可在一次发布中放多个车型，共用正文。仅读取最近 500 条公开发行中的正式版附件，需有 GitHub 提供的 SHA-256。不会读取源码 ZIP、草稿或预发布版。
5. 把 MakotoE233-falco/Asama-Packs 发给朋友。程序不会自动上传、保存账号或需要 GitHub 密码。

## English

Version 1.1.0 adds a hidden language. The title holds a clue. Keep asama-packs/settings.properties when upgrading to retain your unlock in this instance.

Minecraft Java 1.20.1, Fabric, Java 17+. Run the game once. Put the JAR and optional Windows CMD in the instance's mods folder. Open the JAR there with Java or double-click the CMD. The manager looks for Gson 2.10 in the launcher's libraries folder above the instance. Select English at the top right. Use the default MakotoE233-falco/Asama-Packs or enter a public owner/repo, refresh, check trusted packs and save. Changing repositories resets the selection. Select a row to read the original release notes. Unchecking keeps installed files. On the next launch the mod enables selected packs and moves superseded versions and a copy of options.txt into asama-packs/backup. Offline ZIPs go in asama-packs/inbox with optional matching .release.txt files. Packs can contain scripts. Trust every contributor before subscribing.

Publishers can invite collaborators via Settings → Collaborators. Use a new tag for each GitHub Release, attach MTR_Example_v1.2.3.zip or JRT_Example_v1.2.zip and optionally write notes in the body. Publish as a stable release. Keep the prefix and name consistent, increment the numeric version every time, and never publish private material. Only public releases with a GitHub SHA-256 digest are supported. Maximum ZIP size is 512 MiB.

## 日本語

1.1.0 では隠し言語を追加しました。見出しに小さな仕掛けがあります。解放状態はインスタンスごとの asama-packs/settings.properties に保存されます。更新時にも残してください。

Minecraft Java 1.20.1、Fabric、Java 17 以上に対応します。初回起動後、対象インスタンスの mods に JAR と Windows 用の CMD を入れてください。そこで JAR を Java で開くか CMD をダブルクリックします。設定画面は上位の libraries から Gson 2.10 を読み込みます。右上で日本語を選び、既定の MakotoE233-falco/Asama-Packs を確認し、再読み込みし、信頼できるパックにチェックを入れて保存します。配信元の変更で選択はリセットされます。行を選ぶと更新履歴を原文で確認できます。次回起動時に選択したパックを有効にし、旧版と options.txt のコピーを asama-packs/backup に保存します。解除しても導入済みのパックは残ります。オフラインの場合は asama-packs/inbox に ZIP と任意の同名 .release.txt を入れてください。スクリプトを含む場合があるので、配信者を確認してください。

配信者は Settings → Collaborators で共同編集者を招待できます。GitHub Releases で毎回新しいタグを作成し、MTR_Example_v1.2.3.zip または JRT_Example_v1.2.zip を添付してください。本文に更新履歴を書き、正式版として公開します。名前を変えず、バージョン番号を上げてください。非公開の素材はアップロードしないでください。GitHub の SHA-256 が付いた公開ファイルのみ対応し、上限は 512 MiB です。
