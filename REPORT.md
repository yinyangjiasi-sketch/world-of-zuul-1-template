# 软件工程实践一实验报告

## 原始工程结构分析

### 工程概况

World of Zuul 是一个 Java 文本交互探险游戏。玩家从大学主入口房间开始，通过 `go <方向>` 在房间间移动，可使用 `help` 查看帮助，并通过 `quit` 退出。当前地图包含五个房间，出口关系如下：

| 房间 | 可到达方向 |
|---|---|
| 大学主入口外 | east 到演讲厅，south 到计算机实验室，west 到校园酒吧 |
| 演讲厅 | west 到大学主入口外 |
| 校园酒吧 | east 到大学主入口外 |
| 计算机实验室 | north 到大学主入口外，east 到计算机管理办公室 |
| 计算机管理办公室 | west 到计算机实验室 |

### 类职责与关系

```mermaid
classDiagram
    class Main {
        +main(String[] args)
    }
    class Game {
        -Parser parser
        -Room currentRoom
        +Game()
        +play()
        -processCommand(Command command) boolean
    }
    class Parser {
        -CommandWords commands
        -Scanner reader
        +getCommand() Command
        +showCommands()
    }
    class CommandWords {
        -String[] validCommands
        +isCommand(String word) boolean
        +showAll()
    }
    class Command {
        -String commandWord
        -String secondWord
        +isUnknown() boolean
        +hasSecondWord() boolean
    }
    class Room {
        -String description
        -HashMap exits
        +setExit(String direction, Room neighbor)
        +getExit(String direction) Room
        +getLongDescription() String
    }
    Main ..> Game : creates and starts
    Game --> Parser : reads commands
    Game --> Room : manages current room
    Game ..> Command : dispatches commands
    Parser --> CommandWords : validates command word
    Parser ..> Command : creates parsed command
    Room --> Room : connects exits
```

`Main` 创建并启动 `Game`。`Game` 初始化地图、维护当前位置，并在循环中请求 `Parser` 读取命令后分派到帮助、移动或退出逻辑。`Parser` 使用 `CommandWords` 验证首个单词，并将命令词和第二个单词封装为 `Command`。`Room` 负责保存描述及到相邻房间的出口，并生成房间描述。

### 基线观察

- 有效命令为 `go`、`help` 和 `quit`。解析器只保存前两个输入单词，额外单词不会进入 `Command`。
- `Room` 使用映射保存出口，房间内部出口数据通过方法访问。
- 命令执行分派集中在 `Game.processCommand()` 的条件分支中，增加命令需要修改该方法。
- 仓库没有 Maven 或 Gradle 构建文件，也没有现成的单元测试目录。

### 基线运行验证

在 Amazon Corretto 17 和 Maven 3.9.11 环境中编译并运行原版。实测 `help` 列出三条命令，`go south` 和 `go east` 依次到达实验室与办公室，无出口时提示 `There is no door!`。输入 `quit now` 给出参数提示，输入 `quit` 正常退出。

## 改进设计与测试方案

### 命令分派重构

新增 `CommandRegistry` 作为命令名称与处理逻辑的唯一注册表，并由 `Game` 创建后注入 `Parser`。每个命令处理器接收解析后的 `Command`，执行单一命令并返回是否结束游戏。`Parser` 使用该实例判断命令是否有效，`Game.processCommand()` 只负责查找并调用处理器，帮助信息也从注册表生成。这样有效命令列表、帮助信息和实际处理逻辑共用同一来源，未知命令仍通过统一路径提示。

### 扩展职责划分

- **房间物品与 `look`**：新增 `Item` 保存物品名称、描述和重量；`Room` 管理房间物品并生成包含出口与物品的描述；`look` 调用房间描述能力。
- **逐层 `back`**：由 `Game` 保存成功移动前的房间历史。成功的 `go` 才入栈，`back` 弹出并恢复上一房间。
- **玩家背包与负重**：新增 `Player` 保存当前位置、背包及最大负重，并负责拾取、丢弃和重量检查。`take`、`drop`、`items` 通过玩家和当前房间的公开方法协作。

物品转移先验证来源和负重，再执行移除与添加，避免超重或物品不存在时出现部分状态变化。初始负重上限设为 10 个重量单位，作为演示与边界测试用的游戏平衡参数，通过 `Player` 构造参数配置，避免将上限写死在拾取逻辑中。测试分别验证总重为 9 时能拾取重量 1 的物品，以及总重为 9 时不能拾取重量 2 的物品。

### 测试用例计划

| 对象或功能 | 用例 | 预期结果 |
|---|---|---|
| `Room` | 设置出口后按方向查询 | 返回对应房间；不存在的出口返回空值 |
| 命令解析与分派 | 查询现有命令、未知命令、缺少参数和多余参数；执行 `quit` | 已注册命令能被识别并调用对应处理器；未知命令和参数错误有提示；带额外参数的 `quit` 不结束游戏，无参数的 `quit` 结束游戏 |
| 移动与历史 | 成功移动后执行 `back`；无历史时执行 `back` | 返回上一个房间；无历史时位置不变并显示提示 |
| 房间物品 | 空房间和含多件物品时执行 `look` | 描述完整，物品逐项显示，房间状态不变 |
| 玩家拾取 | 拾取存在物品且不超重 | 物品从房间移入背包，总重量正确 |
| 玩家拾取边界 | 拾取不存在物品或会超重的物品 | 操作失败，房间与背包内容均不改变 |
| 玩家丢弃 | 丢弃背包中存在的物品 | 物品回到当前房间，背包重量相应减少 |
| `items` | 查看有物品和空物品清单 | 分别显示房间与背包清单及总重量 |
| 原有命令回归 | 执行 `go`、`help`、`quit` 与未知命令 | 保持原有行为 |

### 已建立的测试基础

仓库新增 `pom.xml`，沿用 `src` 作为源码目录，并使用 `test` 存放测试，并配置 Java 8 语言级别与 JUnit 5。`RoomTest` 检查出口设置、缺失出口和房间描述，`CommandWordsTest` 检查现有命令识别及未知或空命令处理。安装 Java 8 或更新版本及 Maven 后，可在仓库根目录运行 `mvn test`。使用 Corretto 17 和 Maven 3.9.11 运行 `mvn test`，四项基线测试全部通过。
