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
        -Player player
        -Deque previousRooms
        +Game()
        +play()
        -processCommand(Command command) boolean
        -createRooms() Room
        -take(Command command) boolean
        -drop(Command command) boolean
        -eat(Command command) boolean
        -items(Command command) boolean
    }
    class Parser {
        -CommandRegistry commands
        -Scanner reader
        +getCommand() Command
    }
    class CommandRegistry {
        -Map handlers
        +register(String word, handler)
        +contains(String word) boolean
        +find(String word) handler
        +commandList() String
    }
    class Command {
        -String commandWord
        -String secondWord
        -String thirdWord
        +isUnknown() boolean
        +hasSecondWord() boolean
    }
    class Room {
        -String description
        -Map exits
        -List items
        +setExit(String direction, Room neighbor)
        +getExit(String direction) Room
        +getLongDescription() String
    }
    class Item {
        -String name
        -String description
        -int weight
    }
    class Player {
        -String name
        -Room currentRoom
        -List inventory
        -int capacity
        +getName() String
        +getCurrentRoom() Room
        +take(String name)
        +drop(String name) boolean
        +dropAll() int
        +eatCookie() boolean
    }
    Main ..> Game : creates and starts
    Game --> Parser : reads commands
    Game --> Player : manages player state
    Game ..> Command : dispatches commands
    Game --> CommandRegistry : registers and dispatches
    Parser --> CommandRegistry : validates command word
    Parser ..> Command : creates parsed command
    Room --> Room : connects exits
    Room o-- Item : contains
    Player o-- Item : carries
    Game ..> Random : places magic cookie
```

`Main` 创建并启动 `Game`。`Game` 初始化地图和 `Player`，由 `CommandRegistry` 注册命令并分派到处理逻辑。`Parser` 使用同一个注册表验证首个单词，并将命令词及最多两个参数封装为 `Command`。`Room` 负责保存描述、出口和物品，`Item` 保存物品信息，`Player` 负责当前位置、背包和负重检查。

### 基线观察

- 有效命令为 `go`、`help` 和 `quit`。原版解析器只保存前两个输入单词，额外单词不会进入 `Command`。
- `Room` 使用映射保存出口，房间内部出口数据通过方法访问。
- 命令执行分派集中在 `Game.processCommand()` 的条件分支中，增加命令需要修改该方法。
- 原始仓库没有 Maven 或 Gradle 构建文件，也没有现成的单元测试目录。当前版本已补充 Maven 配置和 JUnit 5 测试目录。

### 基线运行验证

在 Amazon Corretto 17 和 Maven 3.9.11 环境中编译并运行原版。实测 `help` 列出三条命令，`go south` 和 `go east` 依次到达实验室与办公室，无出口时提示 `There is no door!`。输入 `quit now` 给出参数提示，输入 `quit` 正常退出。

## 改进设计与测试方案

### 命令分派重构

新增 `CommandRegistry` 作为命令名称与处理逻辑的唯一注册表，并由 `Game` 创建后注入 `Parser`。每个命令处理器接收解析后的 `Command`，执行单一命令并返回是否结束游戏。`Parser` 使用该实例判断命令是否有效，`Game.processCommand()` 只负责查找并调用处理器，帮助信息也从注册表生成。这样有效命令列表、帮助信息和实际处理逻辑共用同一来源，未知命令仍通过统一路径提示。

### 扩展职责划分

- **房间物品与 `look`**：新增 `Item` 保存物品名称、描述和重量；`Room` 管理房间物品并生成包含出口与物品的描述；`look` 调用房间描述能力。
- **逐层 `back`**：由 `Game` 保存成功移动前的房间历史。成功的 `go` 才入栈，`back` 弹出并恢复上一房间。
- **玩家背包与负重**：新增 `Player` 保存姓名、当前位置、背包及最大负重，并负责拾取、丢弃和重量检查。`take`、`drop`、`items` 通过玩家和当前房间的公开方法协作；`drop all` 将背包物品一次放回当前房间。**魔法饼干**：游戏开始时随机在入口、讲堂、酒吧或办公室之一放置饼干；玩家拾取后执行 `eat cookie` 会消耗饼干并将负重上限增加 5。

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
| `drop all` | 背包有多件物品或为空时执行 | 全部物品回到当前房间；空背包给出提示 |
| `items` | 查看有物品和空物品清单 | 分别显示房间与背包清单及总重量 |
| 魔法饼干 | 在可预测的随机位置生成饼干，拾取后执行 `eat cookie`；没有携带时执行该命令 | 饼干消耗且容量增加 5；未携带时提示，饼干不能重复食用 |
| 原有命令回归 | 执行 `go`、`help`、`quit` 与未知命令 | 保持原有行为 |

### 已建立的测试基础

仓库新增 `pom.xml`，沿用 `src` 作为源码目录，并使用 `test` 存放测试，配置 Java 8 语言级别与 JUnit 5。`RoomTest` 检查出口设置、缺失出口和房间描述，`GameTest` 检查命令注册、移动、帮助、退出、未知输入、`look`、`back` 和物品交互，`PlayerTest` 检查玩家姓名、拾取、单件和全部丢弃、物品不存在、负重边界及饼干消费。`GameTest` 检查饼干拾取和进食命令。配置 Checkstyle 检查制表符、通配符导入、代码块括号、修饰符顺序和相等方法约定，规则位于 `config/checkstyle/checkstyle.xml`。使用 Amazon Corretto 17 和 Maven 3.9.11 执行 `mvn --batch-mode --no-transfer-progress verify checkstyle:check javadoc:javadoc`，14 项测试全部通过，Checkstyle 报告 0 项违规，Javadoc 生成成功。`.github/workflows/java-tests.yml` 在推送和 Pull Request 时执行同一质量检查命令。

## 最终实现结果

- `CommandRegistry` 统一提供命令识别、命令帮助和处理器查找，新增命令只需要注册处理器。
- `Room` 支持任意数量的 `Item`，`look` 显示出口和物品描述。
- `Game` 用栈保存成功移动前的房间，`back` 可以连续返回，失败移动不会写入历史。
- `Player` 保存姓名、当前位置和背包，默认负重上限为 10。`take` 在验证物品存在和剩余容量后才执行转移，`drop` 支持丢弃指定物品或全部物品，`items` 显示房间物品、背包物品和总重量。随机出现的魔法饼干被玩家拾取并通过 `eat cookie` 吃掉后，负重上限增加 5，饼干从背包移除且不能重复食用。
- 所有源代码文件包含包、类或方法级 Javadoc，持续集成配置会在推送和 Pull Request 时运行测试。

## Git 开发过程

实现按可独立验证的阶段提交到个人 Fork。提交记录包含构建与基线测试、持续集成配置、命令分派重构、`look`、`back`、玩家身份与批量丢弃、魔法饼干与进食命令。各阶段分别提交并推送，教师可以在仓库的 Commits 页面查看过程记录。
