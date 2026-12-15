# 哔哩流光 · BiliGlow

使用 **Jetpack Compose + [COUI-Kit](https://github.com/ItosEO/COUI-Kit)** 构建的非官方哔哩哔哩 Android 客户端。
推荐流、热门/排行榜、视频/UP 主/番剧搜索、视频详情与评论（排序/回复/发布/点赞/删除、表情与配图、@ 提及与链接、楼中楼预览、作者主页跳转）、DASH 播放、详情页内嵌播放、弹幕、番剧、扫码登录、收藏（取消收藏/新建收藏夹）/关注/稍后再看（列表移除）/个人空间关注等功能均按独立实现接入哔哩哔哩公开接口。

> **非官方声明**：本项目与哔哩哔哩（上海幻电信息科技有限公司）没有隶属、授权或背书关系。应用中的视频、番剧、弹幕、评论、封面等内容均来自哔哩哔哩公开接口，版权归原权利人所有。本项目不提供视频下载、去广告或绕过付费/会员限制的功能。

**发布包**：[`release/BiliGlow-1.6.0.apk`](release/BiliGlow-1.6.0.apk) · SHA-256：`65553dba3c019c426f5d8b7a4140d525cdc4593102e156464ea4f4705655a465`

| 项目 | 值 |
| --- | --- |
| 包名 | `com.itoseo.biliglow` |
| 版本 | `1.6.0`（versionCode 7） |
| 最低系统 | Android 12（API 31） |
| 目标/编译 SDK | 37 / 37.1 |
| UI | Jetpack Compose + COUI-Kit 17.0.1 |
| 播放器 | AndroidX Media3 ExoPlayer 1.11.1 |
| 依赖 | OkHttp 4.12.0、Coil 2.7.0、ZXing 3.5.3、Kotlin Coroutines |
| 签名 | APK Signature Scheme v2，单签名者 `CN=BiliGlow` |

## 界面预览

截图主要采集自 Android 15（API 35）模拟器，部分登录态界面（表情选择器、评论输入条、收藏夹、新建收藏夹、稍后再看与个人空间关注）来自 Android 17 真机；1.6.0 的设置页截图已重新采集。颜色模式以 COUI 原生浅色/深色预设为基础，强调色替换为哔哩哔哩风格的玫红色。

<table>
  <tr>
    <td><img src="docs/screenshots/home.png" width="250" alt="首页"></td>
    <td><img src="docs/screenshots/popular.png" width="250" alt="热门榜"></td>
    <td><img src="docs/screenshots/bangumi.png" width="250" alt="番剧索引"></td>
  </tr>
  <tr>
    <td>首页：热门轮播、继续观看与推荐流</td>
    <td>热门榜与排行榜</td>
    <td>番剧索引：类型、排序与封面网格</td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/search.png" width="250" alt="视频搜索"></td>
    <td><img src="docs/screenshots/search-users.png" width="250" alt="UP 主搜索"></td>
    <td><img src="docs/screenshots/search-bangumi.png" width="250" alt="番剧搜索"></td>
  </tr>
  <tr>
    <td>搜索：视频结果与综合/最多播放/最新排序</td>
    <td>搜索：UP 主结果</td>
    <td>搜索：番剧结果</td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/video-detail.png" width="250" alt="视频详情"></td>
    <td><img src="docs/screenshots/comments.png" width="250" alt="评论区"></td>
    <td><img src="docs/screenshots/replies.png" width="250" alt="评论回复"></td>
  </tr>
  <tr>
    <td>视频详情：关注、点赞、投币、收藏、稍后再看</td>
    <td>评论：热门/最新排序、点赞与回复操作</td>
    <td>评论回复：楼中楼与分页</td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/comment-login.png" width="250" alt="未登录评论引导"></td>
    <td><img src="docs/screenshots/comment-composer.png" width="250" alt="评论输入条"></td>
    <td><img src="docs/screenshots/comment-reply-target.png" width="250" alt="回复指定楼层"></td>
  </tr>
  <tr>
    <td>未登录时在底部引导扫码登录</td>
    <td>评论输入条：表情/图片入口、多行输入与键盘避让</td>
    <td>回复页选择回复对象（楼中楼）</td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/comment-emoji.png" width="250" alt="评论内联表情"></td>
    <td><img src="docs/screenshots/comment-emoji-picker.png" width="250" alt="评论表情选择器"></td>
    <td><img src="docs/screenshots/comment-images.png" width="250" alt="评论配图"></td>
  </tr>
  <tr>
    <td>评论中的 B 站表情按转义符内联渲染</td>
    <td>评论区表情选择器：加载账号可用表情包</td>
    <td>评论配图以网格展示，点按进入全屏查看</td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/player-inline.png" width="250" alt="详情页内嵌播放"></td>
    <td><img src="docs/screenshots/player-inline-comments.png" width="250" alt="内嵌播放时浏览评论"></td>
    <td><img src="docs/screenshots/player-inline-resume.png" width="250" alt="返回详情后继续播放"></td>
  </tr>
  <tr>
    <td>详情页内嵌播放：固定在顶部，可分P切换、暂停与全屏</td>
    <td>内嵌播放时继续向下浏览评论</td>
    <td>退出后保留进度，可继续播放或从头播放</td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/bangumi-detail.png" width="250" alt="番剧详情"></td>
    <td><img src="docs/screenshots/player.png" width="250" alt="播放器"></td>
    <td><img src="docs/screenshots/player-fullscreen.png" width="250" alt="全屏播放"></td>
  </tr>
  <tr>
    <td>番剧详情与选集</td>
    <td>播放器：画质、倍速、弹幕、选集与进度</td>
    <td>横屏全屏播放</td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/player-playlist.png" width="250" alt="播放器选集"></td>
    <td><img src="docs/screenshots/player-seek.png" width="250" alt="进度手势"></td>
    <td><img src="docs/screenshots/player-brightness.png" width="250" alt="亮度手势"></td>
  </tr>
  <tr>
    <td>播放器内选集 / 分P 面板</td>
    <td>双击快进快退、横滑预览进度</td>
    <td>左侧上下滑动调亮度（右侧调音量）</td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/history.png" width="250" alt="观看历史"></td>
    <td><img src="docs/screenshots/me.png" width="250" alt="我的"></td>
    <td><img src="docs/screenshots/settings.png" width="250" alt="设置"></td>
  </tr>
  <tr>
    <td>本机观看历史与续播进度</td>
    <td>未登录状态的“我的”</td>
    <td>设置：外观、播放与数据</td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/login.png" width="250" alt="扫码登录"></td>
    <td><img src="docs/screenshots/home-dark.png" width="250" alt="深色首页"></td>
    <td><img src="docs/screenshots/settings-dark.png" width="250" alt="深色设置"></td>
  </tr>
  <tr>
    <td>扫码登录二维码</td>
    <td>深色模式首页</td>
    <td>深色模式设置</td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/comment-reply-preview.png" width="250" alt="评论楼中楼预览"></td>
    <td><img src="docs/screenshots/comment-mentions.png" width="250" alt="评论 @ 提及"></td>
    <td><img src="docs/screenshots/comment-composer-emoji-preview.png" width="250" alt="输入框内联表情预览"></td>
  </tr>
  <tr>
    <td>评论楼中楼预览：展示预览回复与“查看全部”入口</td>
    <td>回复页 @ 提及：点击进入对应用户空间</td>
    <td>输入框失焦时将草稿中的表情以内联图片预览</td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/favorite-folders.png" width="250" alt="收藏夹弹窗"></td>
    <td><img src="docs/screenshots/new-favorite-folder.png" width="250" alt="新建收藏夹"></td>
    <td><img src="docs/screenshots/watch-later.png" width="250" alt="稍后再看"></td>
  </tr>
  <tr>
    <td>收藏夹弹窗：已收藏标记、取消收藏与新建入口</td>
    <td>新建收藏夹：标题与“仅自己可见”开关</td>
    <td>稍后再看：每行右侧可移除</td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/like-state.png" width="250" alt="点赞状态"></td>
    <td><img src="docs/screenshots/favorite-state.png" width="250" alt="收藏状态"></td>
    <td><img src="docs/screenshots/space-follow.png" width="250" alt="个人空间关注"></td>
  </tr>
  <tr>
    <td>视频详情：点赞后回填“已赞”</td>
    <td>视频详情：收藏后回填“已收藏”</td>
    <td>个人空间头部：关注/已关注按钮</td>
  </tr>
</table>

## 功能

### 发现与浏览

- **首页**：哔哩哔哩首页推荐流（WBI 签名，失败时自动回退旧版推荐接口），顶部为热门大图轮播，上方还展示本机“继续观看”；推荐列表滑到底部自动加载下一页，支持右上角刷新按钮重新获取。
- **热门**：热门榜与排行榜分段切换；排行榜支持全站、动画、音乐、舞蹈、游戏、知识、科技、运动、汽车、生活、美食、动物圈、鬼畜、时尚、娱乐、影视、电影、电视剧、纪录片等分区。
- **追番**：番剧、国创、电影、电视剧、纪录片、综艺索引；最热、评分、最新排序；分页加载。
- **番剧详情**：毛玻璃头图、封面、评分、简介展开、选集；支持从上次观看的剧集与进度继续播放。

### 搜索

- 使用 COUI `SearchBar`，自动弹出键盘；支持热门搜索（来自哔哩哔哩热搜接口）、本机搜索历史、输入联想建议。
- 搜索结果页可切换 **视频 / UP主 / 番剧** 三类目标；视频支持综合、最多播放、最新排序，UP 主结果可进入个人空间，番剧结果可进入番剧详情。
- 搜索结果支持分页加载、自动加载更多与失败重试；标题、昵称与番剧名中的搜索高亮 HTML 标签会被清理，搜索历史最多保存 20 条。

### 视频详情与评论

- 视频详情、UP 主信息、播放/弹幕/收藏/评论数据、发布日期、分P 列表。
- 简介支持展开/收起；简介为空或占位符 `-` 时显示占位文案。
- **页内播放**：点击封面或播放按钮后，视频会直接在详情页顶部内嵌播放，并可固定在顶部继续浏览简介、分P与评论；支持播放/暂停、进度拖动、控制条自动隐藏、分P 切换，以及带当前进度进入横屏全屏播放器。返回详情后保留进度，可继续播放或从头播放。UGC 视频详情已接入。
- 简介标签下直接展示简介内容，不再重复显示“简介”标题。
- 互动：点赞、投币、收藏、关注/取消关注 UP 主、稍后再看与分享（系统分享面板）。需要登录的操作在未登录时进入扫码登录页；登录后会读取并回填点赞、投币、收藏与关注状态；点赞、关注失败时会回退并提示。
- 收藏使用 COUI `SingleChoiceDialog` 在已有收藏夹中选择目标；收藏夹列表在进入详情后预取，加载失败时在点击时重试。已收藏的视频会显示“已收藏”标题和各收藏夹的“（已收藏）”标记，并提供“取消收藏”（移除该视频所在的所有收藏夹）；“新建收藏夹”可填写标题并选择“仅自己可见”，创建后会回到收藏夹弹窗并选中新文件夹，需再点“收藏”才会收藏当前视频（新建收藏夹本身不会自动收藏）。
- 稍后再看：详情页顶栏可加入稍后再看；稍后再看列表每行提供移除按钮，移除成功后立即从列表消失，失败会提示并保留条目。
- 评论区支持 **热门 / 最新** 排序（使用哔哩哔哩新版评论分页游标），UP 主置顶评论会优先展示；每条评论可进入回复页查看全部回复并加载更多。
- **评论作者入口**：点击评论头像或昵称进入该用户的个人空间；详情页与回复页的根评论、楼中楼都支持。
- **评论 @ 提及与链接**：解析 `content.members` 与 `content.jump_url`；正文中的 @ 提及和接口标注的链接可点击，@ 提及点击进入对应用户空间，BV/av 链接在应用内打开视频页，其余链接交给系统浏览器；未能匹配到正文的 `jump_url` 会以链接 chip 展示。
- **楼中楼预览**：视频详情页的根评论下方展示最多 3 条预览回复和“查看全部 N 条回复”，点击预览或入口进入完整回复页（回复页本身不重复展示预览）。
- **评论表情与配图**：解析评论中的 `content.emote` 表情转义符并用图片内联渲染；解析 `content.pictures` 后以网格展示，点按可全屏查看并可切换同一评论的其他图片。
- **表情选择与发图**：登录后评论输入条提供表情包选择器，可加载账号可用的 B 站表情包并以转义符插入正文；图片入口调用系统照片选择器，每条评论最多 9 张且需搭配文字，选择后会显示缩略图、支持移除，发送时先上传图片再随评论发布。
- **输入框表情预览**：当输入框失去焦点且草稿包含已加载表情包中的表情时，输入框内用图片预览这些表情；点击输入框重新聚焦后可编辑，聚焦编辑时仍显示 `[表情名]` 转义符文本。
- **评论互动**：登录后可发表评论、回复评论或特定楼中楼、点赞/取消点赞、删除自己的评论；未登录时点击输入条、点赞入口或在回复页点击回复入口会先进入扫码登录。发表评论后立即显示，回复/删除后详情页会同步刷新，点赞失败会回退并提示。
- **评论输入条**：固定在评论区 / 回复页底部，支持多行输入、1000 字上限与 900 字后的字数提示、键盘避让；包含表情与图片入口、图片缩略图预览和发送中提示；回复页可切换回复对象并显示“回复 @作者”与取消按钮。
- **评论读取与写入**：登录后评论与回复列表携带 Cookie 加载，以读取当前账号的点赞状态并保持分页；未登录仍使用无 Cookie 读取路径，避免访客 Cookie 造成分页截断。评论写入使用 `reply/add`、`reply/action`、`reply/del` 接口与 CSRF 校验；表情包来自 `x/emote/user/panel/web?business=reply`，图片通过 `x/dynamic/feed/draw/upload_bfs` 上传，发表时附带 `picture` JSON。
- 评论正文中的 HTML 实体已解码；相关推荐标签页复用统一视频列表卡片。

### 播放器

- 使用 Media3 ExoPlayer 播放哔哩哔哩 UGC（`bvid + cid`）与番剧（`ep_id + cid`）视频。
- 将哔哩哔哩 playurl 返回的 DASH 视频/音频流组合成静态 MPD 后播放；优先选择 AVC 视频与 AAC 音频，兼顾模拟器和主流设备兼容性。
- 清晰度列表从实际返回的 DASH 流生成（并非所有清晰度都会对未登录用户开放）；画质切换会记住播放位置并继续播放。
- 支持暂停/播放、进度拖动、倍速（0.5x–2.0x）、下一 P/下一集、入场自动续播、横屏全屏（沉浸式系统栏）与返回退出全屏。
- **播放手势**：单击显示/隐藏控制层；双击画面左右两侧分别快退/快进 10 秒；左右滑动预览并跳转进度；左半屏上下滑动调亮度，右半屏上下滑动调音量，操作时显示 HUD 反馈。播放器退出时会恢复原来的窗口亮度。
- **从详情页进入全屏**：在详情页内嵌播放器点击全屏，会以当前播放位置直接进入横屏全屏播放器；返回详情页后可从保存的进度继续。
- **播放器内选集**：番剧显示全部剧集，UGC 多P 视频显示分P 列表；当前项高亮并标注“播放中”，点击即可切换，返回键或点击遮罩关闭面板。
- **倍速记忆**：在倍速菜单中选择的倍速保存在本机，下次进入播放器继续使用。
- **弹幕**：从哔哩哔哩 XML 弹幕接口加载并解压，使用 `XmlPullParser` 流式解析；按车道与文字宽度安排滚动弹幕，支持顶部/底部弹幕、颜色与开关。默认开启，可在设置里调整新视频的默认值。
- 退出播放后记录本机进度；再次进入时可从上次位置继续播放，接近片尾的条目自动从头开始。
- 自动连播：播放结束事件到达后切换到下一 P 或下一集；可在设置中关闭。

### 账号与同步

- **扫码登录**：生成哔哩哔哩登录二维码，使用 ZXing 在本地生成二维码位图；轮询扫码、已扫描待确认、已过期、成功等状态；成功后读取头像、昵称、等级、硬币、关注/粉丝数据。
- 登录 Cookie 只保存在本机；退出登录会尝试注销服务端会话并清空本机 Cookie。
- 登录后可查看：收藏夹列表与收藏夹内容、关注列表、稍后再看、UP 主空间资料与投稿列表；视频详情中也提供收藏、关注与加入稍后再看的互动入口；稍后再看列表支持移除。
- **个人空间**：资料卡、投稿列表和关注/已关注切换；关注按钮仅在登录且不是本人空间时显示，点击后乐观更新，失败回滚。

### 本机数据与设置

- 观看历史（最多 200 条）、搜索历史（最多 20 条）、账号缓存 Cookie、播放设置均保存在本机 `SharedPreferences`。
- 设置项：浅色/深色/跟随系统、简化视觉效果、默认开启弹幕、自动连播、清除观看历史、清除搜索历史、退出登录。
- 关于页展示版本、COUI-Kit、内容来源、开源组件与完整免责声明。

## COUI-Kit 的使用

本项目不是“Material 组件换皮”，基础组件直接来自 COUI-Kit 17.0.1，并使用原生 `CouiTheme` 而不是 Material 3 主题：

- **主题与基础组件**：`CouiTheme`（自定义 `CouiColorScheme`，基于 `CouiPresets` 调整强调色）、`Scaffold`、`TopAppBar`、`SearchBar`、`Group` / `Item` / `Divider` / `Footer`、`Button`、`SegmentedControl`、`Switch`、`Text`、`Icon`、`CouiIcons`、`Menu`、`Dialog`、`SingleChoiceDialog` 等。
- **导航**：主界面在 API 34+ 硬件加速设备上使用 COUI `NavigationBar` + `CouiFloatingRenderer`，搜索动作是标准的 `CouiNavigationBarAction`；API 31–33 或不支持浮动渲染时回退到自绘胶囊底栏。
- **浮层**：`Menu`（清晰度、倍速、排行榜分区、番剧类型、评论排序）、`Dialog`（清除历史/退出登录确认）与 `SingleChoiceDialog`（收藏夹选择）均使用 COUI 的窗口背景源与材质；根节点常驻 `ProvideCouiMenuBackdrop`。
- **进度控件**：播放器在 API 33+ 使用 COUI `ProgressBar`（进度、缓冲、拖动、时间文本），API 31–32 回退到 COUI `Slider`。
- **列表与文字**：设置页、关于页、登录页、“我的”页大量使用 COUI `Group` / `Item` / `Divider` 与语义化文本级别（`CouiTextKind`）；COUI 的 `CouiShape`、`CouiCapsuleShape` 用于卡片与胶囊。
- **媒体专用图形**：首页、TV、播放/暂停、全屏、点赞、投币等 COUI 图标集未覆盖的图形使用 Material Icons 路径（Apache-2.0）自绘，其余操作图标优先使用 `coui-icons`。

### 性能与兼容性取舍

- **简化视觉效果**：软件渲染的模拟器上，COUI 的实时模糊和浮动底栏会让首帧非常慢，甚至触发 ANR。应用会在模拟器上默认打开“简化视觉效果”（顶栏/底栏退化为纯色、番剧头图不启用 RenderEffect 模糊、底栏使用兼容实现）；设置中可手动关闭以查看完整 COUI 毛玻璃与浮动栏。真机默认使用完整效果。
- **图片 CDN 缩放**：封面、海报、头像等展示 URL 会追加哔哩哔哩 CDN 的处理参数（如 `@640w.webp`、`@96w_96h_1c.webp`）。番剧海报原图可达 1.5 MB，缩放后首屏加载明显更快。
- **弹幕解析**：番剧单集弹幕可能有数千条，XML 可达数百 KB。使用 `XmlPullParser` 流式解析并放到后台线程，避免在 Android ICU 正则引擎上对大会话产生异常耗时与内存膨胀。
- **内嵌播放器的 Surface**：详情页内嵌播放器使用 Media3 `PlayerView` 的 `TextureView` 表面（`SurfaceView` 容易在 Compose 圆角裁剪下出现合成异常）；全屏播放器继续使用 `SurfaceView`。
- **列表演进**：首页把轮播、“继续观看”和推荐标题合并为一个稳定首项，避免异步数据到达后在列表顶部插入新项导致轮播被滚出视口。
- **图片重试**：Coil 的 OkHttp 客户端设置了线程池并发、失败重试与较短超时，减少部分 CDN 图片超时造成的空白封面。
- **访客 Cookie 与评论分页**：部分公开读取接口（评论与评论回复）在携带自动生成的访客 Cookie 时会被站点截断分页，`BiliApi` 为这些接口保留无 Cookie 客户端，从而稳定拿到“热门/最新”的完整评论游标。

## 技术实现

```text
app/src/main/java/com/itoseo/biliglow/
├─ MainActivity.kt                 Edge-to-edge 与主题切换
├─ BiliGlowApplication.kt          Coil / 应用图
├─ ViewModels.kt                   BiliGlowViewModel、Home/Popular/Bangumi 列表状态
├─ ui/
│  ├─ BiliGlowApp.kt               路由栈、返回处理、全局 COUI 主题与视觉降级开关
│  ├─ MainShell.kt                 COUI Scaffold、底栏与主标签
│  ├─ AppRoute.kt                  路由定义
│  ├─ screens/                     首页、搜索、详情、播放器、登录、我的等
│  └─ components/                  COUI 风格卡片、图标、通用控件与提示
└─ data/
   ├─ BiliApi.kt                   OkHttp、CookieJar、WBI 签名、登录二维码
   ├─ BiliRepository.kt            接口调用与 JSON 解析
   ├─ BiliPrefs.kt                 本机设置、历史、Cookie 用户缓存
   ├─ Playback.kt                  DASH -> 最小 MPD 与 MediaSource 构造
   ├─ Danmaku.kt                   XML 弹幕解压与解析
   └─ Models.kt                    数据模型
```

- **网络**：OkHttp 统一设置桌面 UA、Referer 与 Cookie；`BiliCookieStore` 只对 `bilibili.com` 域发送 Cookie，不会把登录态发送给图片/CDN。WBI 签名按哔哩哔哩前端规则实现并缓存密钥 6 小时。
- **播放**：`PlaybackMedia` 将选中的视频/音频 Representation 与 `SegmentBase` 拼装成静态 MPD 写入应用缓存目录，再由 `DashMediaSource` 播放；如果 DASH 不可用则退回 `durl` 的单段/首段 MP4。
- **数据保存**：观看历史以 `bvid:cid`（番剧为 `ep:ep_id`）为键去重并记录分P、线路时长与播放位置；设置和历史都只在本机。
- **依赖**：AGP 9.4.1、Kotlin Compose 插件 2.4.20、Gradle 9.7.0、Compose BOM alpha 2026.08.01。

## 构建与安装

环境要求：JDK 17 或 21、Android SDK Platform 37.1。

```powershell
# 调试包
./gradlew.bat :app:assembleDebug

# 发布包（先准备 keystore.properties）
./gradlew.bat :app:assembleRelease
```

`keystore.properties` 示例（不要提交到版本库）：

```properties
storeFile=keystore/biliglow.jks
storePassword=******
keyAlias=biliglow
keyPassword=******
```

安装已构建的发布包：

```powershell
adb install -r release/BiliGlow-1.6.0.apk
```

发布包 SHA-256 也在 [`release/BiliGlow-1.6.0.apk.sha256`](release/BiliGlow-1.6.0.apk.sha256) 中。

## 验证记录

验证环境：AVD `jinyue_test`（API 35，x86_64，软件渲染，1080×2400）；另在真机 OnePlus PYB110（Android 17）上安装 1.6.0 发布包，验证登录态互动、评论输入框表情预览、收藏夹/新建收藏夹弹窗、稍后再看与个人空间关注；1.6.0 最终发布包也已安装到模拟器。表情选择与带图发布按用户反馈已在本机测试。除标注“调试构建”的项目外，以下项目都使用签名的 Release APK 实际点击验证；部分历史项目沿用 1.5.0 验证记录：

- [x] 冷启动进入首页；推荐流、热门轮播、图片加载（简化视觉效果开启，无 ANR / OOM）。
- [x] 热门榜、排行榜分区切换、分区菜单与返回。
- [x] 番剧索引、番剧详情、选集。
- [x] 搜索：输入联想、提交搜索、视频/UP 主/番剧分类切换；Release 构建上验证了分类切换与空结果提示，实际 UP 主/番剧结果列表和搜索分页在调试构建上验证。
- [x] 视频详情、简介/评论/相关推荐标签；评论正文 HTML 实体已正确显示；点赞/投币/收藏/关注/稍后再看入口及未登录跳转（入口与跳转在调试构建上验证）。
- [x] 视频详情内嵌播放（Release）：点击“立即播放”后在当前页播放；控制条自动隐藏与恢复；暂停/继续；内嵌播放时继续滚动浏览评论；在 100P 视频中从 P1 切换到 P2 后重新加载；以当前进度进入横屏全屏播放器；返回详情后保留进度并显示“继续播放 / 从头播放”；应用进入后台后返回，内嵌播放器处于暂停状态。
- [x] 视频详情简介区域：只保留标签栏的“简介”，移除内容区重复的“简介”标题。
- [x] 评论：热门/最新排序、UP 主置顶、回复页与回复分页（调试构建）。
- [x] 评论互动（调试构建，真实账号）：发表顶层评论、回复根评论、选择楼中楼回复对象并显示目标输入条、顶层评论与回复点赞/取消点赞、删除自己的评论和回复（删除确认弹窗与刷新），以及评论页/回复页的登录拦截；测试内容已立即删除并从“最新”评论列表中消失。
- [x] 登录后评论读取（调试构建）：携带登录 Cookie 读取评论与回复、点赞状态并返回多条评论，未出现访客 Cookie 下的分页截断；评论列表可滚动并保持底部输入条。Release 1.5.0 上验证了未登录评论输入条与回复页登录引导。
- [x] 评论输入与键盘（调试构建）：多行评论输入框聚焦、发送按钮随内容启用、键盘弹起时输入条上移、返回键先收起键盘、回复对象可取消；Release 1.5.0 真机确认登录后的评论输入条显示。
- [x] 评论作者入口：点按评论作者头像/昵称进入对应用户空间（模拟器调试构建，公开评论数据）。
- [x] 评论富媒体：公开评论中的 B 站表情内联渲染（如 `[笑哭]`）、评论配图网格与全屏查看/切换/关闭（模拟器调试构建）；Release 1.5.0 模拟器上确认公开评论配图正常展示。
- [x] 表情选择器：登录后的真机加载到账号可用表情包（含小黄脸与同人动态表情包）；表情选择与带图发布按用户反馈已在本机测试，本次未额外发布公开测试内容。
- [x] UGC 视频与番剧真实播放（DASH + MPD，Media3 ExoPlayer，音频/视频解码均启动）。
- [x] 播放器手势：双击快进/快退、横滑预览进度、左右半屏亮度/音量手势与 HUD（调试构建）；Release 构建上验证了横滑进度手势。
- [x] 播放器内选集面板：打开面板、返回键关闭、从面板切换剧集（Release 构建验证了打开/关闭，切换在调试构建验证）。
- [x] 倍速记忆：在播放器中选择 1.5x 后退出再进入，倍速保持（调试构建验证）。
- [x] 退出播放页后的继续观看与本机历史记录（持久化重启在调试构建上验证）。
- [x] 浅色/深色主题切换、设置页、简化视觉效果开关界面、版本 1.6.0 展示（1.6.0 已重新截取设置页浅色/深色截图）。
- [x] 扫码登录：二维码生成、扫码确认与登录成功；登录后可正常读取评论和回复数据。
- [x] 发布 APK 使用 `apksigner` 校验通过（v2 签名），并成功在真机与模拟器上启动。
- [x] 调试构建：手动下一集、弹幕开/关、清晰度切换、全屏与返回退出全屏、COUI 确认弹窗与清晰度菜单。

### 1.6.0 新增验证

以下项目均在 1.6.0（versionCode 7）代码上验证：

- [x] 评论 @ 提及：公开评论中的 `@分析学爱好者` 已渲染为可点击文本，点击进入对应用户空间（模拟器调试构建，1.6.0 代码，真实公开评论）。
- [x] 楼中楼预览：视频详情页根评论下方显示预览回复和“查看全部 N 条回复”，点击“查看全部”进入回复页；真机 Release 1.6.0 的公开评论中也显示了预览。
- [x] 输入框内联表情预览：真机 Release 1.6.0 登录态下选择表情后，输入框失焦时显示表情图片；聚焦后显示 `[表情名]` 转义符文本。测试草稿已清空，未发送。
- [x] 互动回填与可逆切换：真机 Release 1.6.0 登录态下执行点赞→取消、收藏→取消收藏、详情页关注→取消关注、个人空间关注→取消关注；按钮状态与图标正确回填，测试后均恢复到原状态。未点击投币（会消耗硬币，本轮未获授权）。
- [x] 收藏夹状态：真机 Release 1.6.0 登录态下把测试视频收藏到已有收藏夹后，弹窗标题显示“已收藏”，默认收藏夹显示“（已收藏）”，并出现“取消收藏”；执行取消收藏后状态恢复。
- [x] 新建收藏夹弹窗：真机 Release 1.6.0 打开弹窗、标题输入与“仅自己可见”开关、键盘弹起显示正常；取消后返回收藏夹弹窗。未提交创建，因此未留下测试收藏夹。
- [x] 稍后再看：真机 Release 1.6.0 中把稍后再看的第一个视频移除，确认列表消失并出现新首项；随后通过 BVID 搜索重新打开该视频并加入稍后再看，确认其重新出现在列表首位，列表成员已恢复。
- [x] 个人空间关注按钮：真机 Release 1.6.0 打开 UP 主空间，点击“关注”变为“已关注”，再点击恢复“关注”。
- [x] 设置页版本展示：1.6.0 模拟器 Release 上重新采集浅色/深色设置截图，页面显示版本 1.6.0。

未完成端到端验证 / 已知边界：

- **本轮未授权的写操作**：按用户授权范围，本轮只做了可逆互动（点赞、收藏、关注、稍后再看添加/移除）；投币未执行（会消耗硬币），新建收藏夹只验证了弹窗与取消、未提交创建，公开测试评论/楼中楼未发布或删除（因此详情主评论列表删除与楼中楼发送未在本轮复测）。相关代码路径保留；需要时可再获授权复核。
- **评论链接**：已实现 `content.jump_url` 解析、正文链接点击和未匹配链接 chip；测试数据中没有找到带 `jump_url` 的公开评论，本轮未点击验证真实链接跳转（BV 链接应进入应用内视频页，其他链接交给系统浏览器）。
- **其它登录接口**：收藏夹内容页、关注列表、投币（会消耗硬币）和评论写入未在本轮逐项复核。本轮已用真实账号验证视频点赞/取消、收藏夹选择/取消、关注/取消关注、稍后再看添加/移除与个人空间关注；UP 主空间资料卡与投稿列表在真机 Release 1.6.0 加载成功（已加载 30 个），部分网络下 `x/space/wbi/arc/search` 仍可能被站点风控返回 HTTP 412，界面会给出可重试的错误提示。
- **自动连播**：按 `Player.STATE_ENDED` 事件实现并支持切换下一 P/下一集；手动“下一集”已验证，完整等待一集结束的自动切换未做专项验证。
- **完整 COUI 模糊路径**：真机默认启用完整 COUI 顶栏模糊与浮动 `NavigationBar`，已在 OnePlus PYB110 上安装启动验证（无 ANR）；但对新版本所有交互页的模糊绘制未逐页截图验证。软件渲染模拟器上验证的是“简化视觉效果”路径。
- **热搜接口**：搜索页的热门搜索来自站点热搜接口，偶发返回空时页面会给出提示并允许直接输入关键词。
- **内嵌播放器范围**：页内播放目前只接入 UGC 视频详情；番剧详情仍沿用直接进入播放器的路径。内嵌播放器为轻量模式，弹幕、清晰度/倍速菜单与手势在全屏播放器中提供。
- **评论入口范围**：本轮验证了评论读取、@ 提及跳转、楼中楼预览和输入框表情预览；由于未获公开发布/删除评论的授权，详情页主评论列表删除与楼中楼发送未在本轮复测，沿用 1.5.0 记录：通过回复页删除自己的评论/回复已验证，详情页评论列表的同款删除入口未单独点击复核，楼中楼回复对象选择与输入条切换已验证，楼中楼发送未单独执行。

## 已知限制

- 不包含直播、动态、会员购、下载缓存、弹幕发送、CC 字幕以及账号动态流。
- 搜索现已覆盖视频、UP 主与番剧，但暂不支持专栏、直播等其它搜索类型；UP 主搜索不支持排序筛选。
- 收藏弹窗目前为单选收藏夹；取消收藏会移除该视频所在的所有收藏夹；支持新建收藏夹，但暂不支持删除、重命名或批量管理。稍后再看列表支持移除，详情页仍只支持添加；稍后再看列表只加载第一页（最多 20 条）。
- 投币目前固定投 1 枚，不提供投币数量选择或一键三连。
- 评论的文本/表情/图片写操作仅覆盖视频评论区；图片评论最多 9 张且必须搭配文字，客户端会将所选图片压缩为 JPEG，暂不保留动图动画；评论输入框失焦时会用图片预览草稿中已识别的表情，聚焦编辑时仍显示 B 站转义符文本，发送后按图片渲染；暂不支持在编辑区插入 @ 提及、置顶、举报、编辑与评论搜索，也不支持在客户端购买或管理表情包。评论中的 @ 与链接仅在接口返回 `content.members`/`content.jump_url` 时渲染，普通裸链接文本不会自动识别。
- 播放器暂不支持画中画、后台音频/通知栏控制、投屏与画面比例切换；手势也不包含长按 2 倍速与锁定屏幕。
- 详情页内嵌播放器不支持后台播放；离开详情页或应用进入后台时会自动暂停并保存进度。
- 清晰度、番剧可播范围和会员内容完全取决于哔哩哔哩对当前账号/地区的返回结果；未登录只能获取站点允许的清晰度。
- 本客户端依赖站点的非公开官方接口，接口或风控策略变化可能导致部分页面需要重试或暂时不可用。
- 应用没有自建服务器，不收集遥测数据；无法保证第三方 CDN 侧的数据可用性。
- 本项目只实现了 Android 端，最低 Android 12，未针对平板、折叠屏或横屏首页做专门布局。

## 隐私与免责声明

- **本机数据**：登录 Cookie、账号资料缓存、观看历史、搜索历史和设置都只保存在应用私有存储中；卸载应用会清除它们。
- **登录**：登录仅用于向哔哩哔哩请求你的收藏、关注、稍后再看和更高清晰度；登录 Cookie 不会发送到哔哩哔哩之外的站点。
- **无遥测**：应用没有广告 SDK、崩溃统计 SDK 或自建服务器。
- **非官方**：本项目与哔哩哔哩官方没有隶属、授权或背书关系，使用的名称、图标与界面均为本项目自有或开源组件；哔哩哔哩内容版权归原权利人所有。
- 使用本项目访问第三方站点时，请遵守哔哩哔哩用户协议和当地法律法规。

## 许可与致谢

- 本项目源码采用 **GPL-3.0**，见 [LICENSE](LICENSE)。
- [COUI-Kit](https://github.com/ItosEO/COUI-Kit)：ColorOS 风格 Compose 组件与效果库，MPL-2.0。
- [Material Icons](https://fonts.google.com/icons)：部分媒体图标路径，Apache-2.0。
- AndroidX / Jetpack Compose / Media3 / OkHttp / Coil / ZXing 等依赖遵循各自开源许可。
- 第三方声明汇总见 [NOTICE](NOTICE)。

---

**哔哩流光 BiliGlow 1.6.0** · 用 COUI-Kit 把哔哩哔哩装进一个更轻盈的客户端。
