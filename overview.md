# RocketMQ Manager — UI 紧凑专业风格重设计

## 完成内容
- 参考 `/Users/mac/Downloads/tmp` 中 RocketMQ Assistant 截图，对 `MainApp.java` 的嵌入式 CSS 与布局代码进行了全面重构，使表格、弹窗、整体主题更紧凑、精致、专业。
- 重新编译并通过 `build.sh` 验证，`rocketmq-manager.jar` 生成正常。
- 已提交并推送至 Gitee：`1b06bc9`（main 分支）。

## 关键改动
1. **整体尺寸收紧**：root 字号 13px；侧边栏 248px→220px；顶栏 60px→48px；按钮/输入框高度 38px→32px。
2. **专业蓝主色**：选中态、主按钮、Tab 选中、单选/复选框由 teal 改为 `#2563eb`，hover `#1d4ed8`；顶栏改为深色 `#0b1120`。
3. **表格更紧凑**：表头 30px、行高 28px、字体 12px；增加横向/竖向网格线；选中行蓝底白字。
4. **弹窗更紧凑**：header 14px、content 13px、按钮 30px，padding 统一收紧。
5. **连接表单**：padding 与间距减半，输入框宽度 320px，标题 20px。
6. **左侧列表**：搜索框、过滤行、列表行高与 padding 全部收紧；选中态改为蓝底白字。
7. **消息工具栏**：间距 8→6，按钮/单选框/下拉框尺寸更小。
8. **列表选中行颜色**：由深蓝 `#2563eb` 改为浅蓝 `#dbeafe` 背景 + 深蓝 `#1e40af` 文字，避免左侧列表选中文字看不清。
9. **左侧导航栏可折叠**：底部增加折叠/展开按钮；展开 220px 显示完整品牌+文字，折叠 64px 仅显示图标，为数据区腾出空间。
10. **消息表格 MessageBody 列自适应**：监听表格宽度，将其他列占用后的剩余宽度自动分配给 MessageBody 列。
11. **弹窗更紧凑统一**：标题 13px、内容/按钮 12px；按钮增加垂直内边距避免文字挤压，padding 整体收紧。
12. **表格选中与 hover 样式统一**：新增 `.table-row-cell:hover` 浅蓝背景；`.table-row-cell:selected:hover` 深蓝背景+白字；强制单元格焦点态文字为白色。
13. **所有列表样式统一**：表格、左侧列表（fav/left）、消息列表（msg-list）的选中统一为 `#2563eb` 蓝底白字加粗；选中+hover 统一为 `#1d4ed8` 深蓝背景白字加粗。
15. **表格加载后不默认选中**：移除消息加载后自动 `select(0)` 与 `showMsg` 的逻辑，加载后列表保持无选中状态，需用户手动点击。
16. **空数据提示居中**：`msgList` / `msgTable` 的 placeholder 改为"没有符合条件的记录"，使用 `StackPane` 包裹确保在空白区域居中显示。
17. **Broker/Topic 列表选中样式统一**：重写自定义 CellFactory，监听 `selectedProperty`，选中时把内部 Label 文字/标签颜色切换为白色，与左侧列表统一蓝底白字加粗效果。

## 验证
- `./build.sh` 成功生成 `rocketmq-manager.jar`。
- `git push origin main` 成功（提交 `7b4e76b`）。

## 后续可选
- 在实际环境中运行，检查高分屏/低分辨率下的表格列宽与弹窗大小。
- 如需恢复 teal 主色或进一步调整，可继续基于 CSS 令牌微调。
