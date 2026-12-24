# 软件工程实践一实验报告

## 实验主题与目标

本实验以 World of Zuul 校园文字探险游戏为基础，练习阅读和维护现有 Java 工程、拆分程序职责、扩充功能、编写测试，以及通过 Git 记录开发过程。原有五房间地图和基本命令继续使用，玩家现在可以查看房间物品、沿来路逐步返回，并在负重限制下管理背包和寻找魔法饼干。

| 模板要求 | 实验成果 |
|---|---|
| 阅读、运行并描述样例工程 | 记录原版运行行为，绘制原始和扩充后两张 UML 类图 |
| 注释与编码规范 | 在包、类和主要方法中补充 Javadoc，对生产和测试源码运行 Checkstyle |
| 修正命令分派设计 | 以 `CommandRegistry` 统一命令识别、处理器查找和帮助列表 |
| 完成约三项扩充 | 房间物品与 `look`、逐层 `back`、玩家背包与魔法饼干，分别对应模板参考第 1 项、第 2–3 项和第 5 项 |
| 编写测试并维护版本 | 使用 Maven 与 JUnit 5，分阶段提交，使用 GitHub Actions 验证 |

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

### 原版 UML 类图

```mermaid
classDiagram
    Main ..> Game : 创建并启动
    Game --> Parser : 读取命令
    Game --> Room : 保存当前位置
    Game ..> Command : 分派命令
    Parser --> CommandWords : 验证命令词
    Parser ..> Command : 创建命令
    Room --> Room : 通过出口连接
```

原版 `Game` 同时管理地图、当前位置、交互循环和命令分派。`Parser` 从终端读取一行，用 `CommandWords` 判断命令是否有效，并将结果封装为 `Command`。`Room` 保存房间描述和方向到相邻房间的映射。

### 基线观察

- 有效命令为 `go`、`help` 和 `quit`。原版解析器只保存前两个输入单词，额外单词不会进入 `Command`。
- `Room` 使用映射保存出口，房间内部出口数据通过方法访问。
- 命令执行分派集中在 `Game.processCommand()` 的条件分支中，增加命令需要修改该方法。
- 原始仓库没有 Maven 或 Gradle 构建文件，也没有现成的单元测试目录。当前版本已补充 Maven 配置和 JUnit 5 测试目录。

### 基线运行验证

在 Amazon Corretto 17 和 Maven 3.9.11 环境中编译并运行原版。实测 `help` 列出三条命令，`go south` 和 `go east` 依次到达实验室与办公室，无出口时提示 `There is no door!`。输入 `quit now` 给出参数提示，输入 `quit` 正常退出。

## 改进设计与功能实现

### 扩充后 UML 类图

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
        ~take(String name) TakeResult
        ~drop(String name) boolean
        ~dropAll() int
        ~eatCookie() boolean
    }
    Main ..> Game : creates and starts
    Game --> Parser : reads commands
    Game --> Player : manages player state
    Game ..> Command : dispatches commands
    Game --> CommandRegistry : registers and dispatches
    Parser --> CommandRegistry : validates command word
    Parser ..> Command : creates parsed command
    Room --> Room : connects exits
    Game --> Room : tracks previous rooms
    Player --> Room : occupies
    Room o-- Item : contains
    Player o-- Item : carries
    Game ..> Random : places magic cookie
```

`Main` 创建并启动 `Game`。`Game` 初始化地图和 `Player`，由 `CommandRegistry` 注册命令并分派到处理逻辑。`Parser` 使用同一个注册表验证首个单词，并将命令词及最多两个参数封装为 `Command`。`Room` 负责保存描述、出口和物品，`Item` 保存物品信息，`Player` 负责当前位置、背包和负重检查。

### 命令分派重构

新增 `CommandRegistry` 作为命令名称与处理逻辑的唯一注册表，并由 `Game` 创建后注入 `Parser`。每个命令处理器接收解析后的 `Command`，执行单一命令并返回是否结束游戏。`Parser` 使用该实例判断命令是否有效，`Game.processCommand()` 只负责查找并调用处理器，帮助信息也从注册表生成。这样有效命令列表、帮助信息和实际处理逻辑共用同一来源，未知命令仍通过统一路径提示。

### 扩展职责划分

- **房间物品与 `look`**：新增 `Item` 保存物品名称、描述和重量；`Room` 管理房间物品并生成包含出口与物品的描述；`look` 调用房间描述能力。
- **逐层 `back`**：由 `Game` 保存成功移动前的房间历史。成功的 `go` 才入栈，`back` 弹出并恢复上一房间。
- **玩家背包与负重**：新增 `Player` 保存姓名、当前位置、背包及最大负重，并负责拾取、丢弃和重量检查。`take`、`drop`、`items` 通过玩家和当前房间的公开方法协作；`drop all` 将背包物品一次放回当前房间。**魔法饼干**：游戏开始时随机在入口、讲堂、酒吧或办公室之一放置饼干；玩家拾取后执行 `eat cookie` 会消耗饼干并将负重上限增加 5。

物品转移先验证来源和负重，再执行移除与添加，避免超重或物品不存在时出现部分状态变化。初始负重上限设为 10 个重量单位，作为演示与边界测试用的游戏平衡参数，通过 `Player` 构造参数配置，避免将上限写死在拾取逻辑中。测试分别验证总重为 9 时能拾取重量 1 的物品，以及总重为 9 时不能拾取重量 2 的物品。

### 实现细节与边界行为

| 功能 | 实现与边界行为 | 主要代码 |
|---|---|---|
| 命令分派 | 将命令词映射到处理器。新增命令时，在注册处绑定处理方法即可，解析器和帮助列表会使用同一份注册表 | [CommandRegistry.java](src/cn/edu/whut/sept/zuul/CommandRegistry.java)、[Parser.java](src/cn/edu/whut/sept/zuul/Parser.java) |
| 房间物品 | 房间用列表保存物品，物品记录名称、描述和正整数重量。`look` 显示位置、出口和物品，空房间显示 `Items here: none` | [Room.java](src/cn/edu/whut/sept/zuul/Room.java)、[Item.java](src/cn/edu/whut/sept/zuul/Item.java) |
| 逐层返回 | 成功移动时把原房间压入栈；每次 `back` 弹出一个房间。无效移动不记录，历史为空时提示。返回只改变位置，已拾取或放下的物品仍保留当前状态 | [Game.java](src/cn/edu/whut/sept/zuul/Game.java) |
| 玩家与背包 | `Player` 保存姓名和当前位置，游戏默认姓名为 `Player`。背包以重量限制携带量。超重时物品留在房间，`drop all` 则将背包物品全部放进当前房间 | [Player.java](src/cn/edu/whut/sept/zuul/Player.java) |
| 魔法饼干 | 每局创建一块重量为 1 的饼干。玩家先拾取，再输入 `eat cookie`。饼干从背包移除，负重上限从 10 升至 15。未携带时给出提示 | [Game.java](src/cn/edu/whut/sept/zuul/Game.java)、[Player.java](src/cn/edu/whut/sept/zuul/Player.java) |

## 运行与功能演示

在仓库根目录使用 JDK 17 和 Maven 构建并启动游戏。

```bash
mvn package
java -cp target/classes cn.edu.whut.sept.zuul.Main
```

### 回退、超重和批量丢弃

从入口开始按表中顺序输入指令。演示用的三件物品固定放在计算机实验室。

| 输入 | 预期看到的行为 |
|---|---|
| `go south` → `look` | 到达实验室，显示出口及 `manual`（1）、`toolkit`（9）、`battery`（2） |
| `take toolkit` → `take battery` | 工具箱拾取成功，电池因总重会达到 11 而被拒绝，提示 `Too heavy: battery` |
| `take manual` → `items` | 手册拾取成功，背包重量为 `10/10`，房间只剩重量为 2 的电池 |
| `drop all` → `items` | 两件物品放回实验室，背包恢复 `0/10`，房间物品总重恢复为 12 |
| `go east` → `back` → `back` → `back` | 从办公室退回实验室，再回入口，最后提示没有可回退的房间 |

### 魔法饼干

在入口、演讲厅、校园酒吧和计算机管理办公室用 `look` 寻找饼干。找到后，在背包还有至少 1 单位余量时输入 `take cookie`，再输入 `eat cookie`，即可看到容量升至 15 的提示。用 `items` 检查背包重量和新上限，再输入一次 `eat cookie`，会提示当前没有携带饼干。

## 测试与代码质量

### 验证场景与预期结果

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

### 测试实现与结果

Maven 沿用 `src` 和 `test` 作为源码与测试目录，按 Java 8 语言级别编译，使用 JUnit 5 运行测试。

| 测试类 | 用例数 | 实际验证内容 |
|---|---:|---|
| `RoomTest` | 2 | 查询存在及缺失的出口，检查位置与出口描述 |
| `PlayerTest` | 4 | 玩家姓名及批量丢弃，负重恰好达上限与超重，跨房间丢弃和物品缺失，饼干消耗与防止重复食用 |
| `GameTest` | 8 | 通过命令输入和输出验证原有交互、房间查看、逐层回退、拾取和丢弃、清单、批量丢弃及饼干命令 |

`GameTest` 注入输入和输出流，以脚本模拟玩家操作。饼干随机落在入口时，原本预期入口为空的测试会偶发失败，因此房间查看与饼干用例使用固定选择的随机源。房间查看测试将饼干放在演讲厅，进食测试将饼干放在入口，便于稳定验证对应场景。

### 注释、静态检查与持续集成

Javadoc 说明包和类的职责、方法参数及返回值。Checkstyle 检查生产与测试源码中的制表符、通配符导入、控制语句括号、修饰符顺序、`switch` 的 `default` 位置及 `equals` 与 `hashCode` 成对定义。规则见 [checkstyle.xml](config/checkstyle/checkstyle.xml)。

```bash
mvn --batch-mode --no-transfer-progress verify checkstyle:check javadoc:javadoc
```

使用 Amazon Corretto 17 和 Maven 3.9.11 完成验证，14 项测试全部通过，Checkstyle 按配置规则报告 0 项违规，Javadoc 成功生成。推送和 Pull Request 触发相同的检查命令。参见 [GitHub Actions 运行记录](https://github.com/yinyangjiasi-sketch/world-of-zuul-1-template/actions/runs/51516714215)。

## 最终实现结果

- `CommandRegistry` 统一提供命令识别、命令帮助和处理器查找，新增命令只需要注册处理器。
- `Room` 支持任意数量的 `Item`，`look` 显示出口和物品描述。
- `Game` 用栈保存成功移动前的房间，`back` 可以连续返回，失败移动不会写入历史。
- `Player` 保存姓名、当前位置和背包，默认负重上限为 10。`take` 在验证物品存在和剩余容量后才执行转移，`drop` 支持丢弃指定物品或全部物品，`items` 显示房间物品、背包物品和总重量。随机出现的魔法饼干被玩家拾取并通过 `eat cookie` 吃掉后，负重上限增加 5，饼干从背包移除且不能重复食用。
- 所有源代码文件包含包、类或方法级 Javadoc，持续集成配置会在推送和 Pull Request 时运行测试。

## Git 开发过程

在个人 Fork 的 `master` 分支上按功能维护版本。以下提交可以用于查看每个阶段的文件变化和实现过程。

| 阶段 | 提交 | 可查阅的成果 |
|---|---|---|
| 建立项目基线 | `2790f81`、`8ebda4d` | Maven、基线测试和 GitHub Actions |
| 调整命令结构 | `1b249d7` | 命令注册表、解析和分派改造、源码注释 |
| 扩充地图交互 | `f2e7968`、`a1c0ddd` | 房间物品、`look` 和多步 `back` |
| 扩充玩家交互 | `e88fa97`、`eff7960`、`1d8bce1` | 背包、负重、姓名、批量丢弃和魔法饼干 |
| 完善交付检查 | `0be2d84`、`12469df` | 修复随机测试偶发失败，补齐报告并加入静态检查 |

[查看 GitHub 提交记录](https://github.com/yinyangjiasi-sketch/world-of-zuul-1-template/commits/master/)
