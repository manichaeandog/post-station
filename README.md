# 校园快递驿站管理系统

大学课程项目。架构保持 **PCMEF+**，对齐 Maciaszek 与 Liong《Practical Software Engineering》（2004）里 EMS 的 **Iteration 1 Refactored**：控制层按用例拆开，中介层拆成面向控制层的入口、Data Mapper、Identity Map 和 Unit of Work。这不是单一的 `CActioner` / `MBroker`，也不是邮件系统的领域模型。

本目录可以直接放到 `F:\homework\Advanced Software Engineering\Post Station Master`，用 IntelliJ IDEA 或 Eclipse 以 Maven 项目打开 `pom.xml`。

## 这一迭代做了什么

打通一条工作人员到学生的闭环：

**入库 → 上架 / 取件码 → 到件通知 → 学生取件核销**

- 工作人员记录一件包裹入库。状态为「已入库」，此时没有货架，也没有取件码。
- 把这件包裹放到一个可用且未满的货架上，货架占用数加一。
- 生成 6 位取件码，状态改为「待取」，应取时间是三天后。
- 给收件学生发一封到件通知。同一包裹只发一次。通知里有运单号、快递公司、货架和取件码。
- 学生查看自己的待取包裹和通知，输入正确的取件码后核销。状态改为「已取」，写下取件记录，货架占用数减一。学生自助核销时取件记录不填工作人员。
- 取件码错误、包裹还没到「待取」、已经取走、或不是本人的包裹，都会被拒绝，并且不改变状态。
- 超时提醒：只处理「待取」且应取时间已过的包裹，把状态改为「超时」，并给该生发一封种类为「超时」的通知。每件最多一封。未到期、已取、仍是已入库、或已经超时的，不改状态，也不重复发通知。取件码生成时已经把应取时间设为三天后。
- 代取：收件学生为自己的「待取」包裹指定另一名学生，申请状态为「待审」。同一包裹已有「待审」或「通过」的申请时不能再提交。工作人员只能审核「待审」申请；通过后给代取学生发一封种类为「系统」的通知，正文含运单号、货架和取件码。申请人可以取消「待审」或尚未完成的「通过」申请。代取人凭正确取件码完成「通过」的申请：申请变为「已完成」，包裹变为「已取」，货架占用减一，不写取件记录。收件人自己核销成功后，这件包裹上「待审」和「通过」的申请改为「已取消」。
- 批量入库：一次提交多件。先校验全部条目（空批次、缺项、重量为负、本批运单号重复、运单号已入库、学号不存在），全部通过后再一起写入，最后提交一次。任一失败都不改状态。单件入库走同一套规则。审计记「入库」或「批量入库」。
- 拦截退回：只处理「已入库」「待取」「超时」的包裹。状态改为「退回」，写入种类为「拦截」且已处理的异常记录，释放占用的货架，取消未完成的代取申请，审计记「拦截退回」。拒绝时不改状态。
- 破损与丢失：同样只处理上述三种状态。状态改为「异常」，写入种类为「破损」或「丢失」且未处理的异常记录，释放货架，取消未完成的代取，并向收件学生发一封种类为「异常」的通知。审计记「破损登记」或「丢失登记」。
- 审计查询：可按工号、操作、起止时间筛选审计记录。工号不存在时提示「没有这个工号。」，不改数据。
- 日报：按自然日汇总入库、取件、超时、异常（含拦截记录）和代取申请次数。已有当日记录时 `daily` 直接返回，没有则计算并写入；`refresh` 会重新计算并覆盖。审计记「生成日报」。

进入系统时要选择工作人员或学生，并核对工号 / 学号和口令。口令以 SHA-256 摘要比较，数据库不存明文。这一步只为演示闭环，没有更细的权限。

业务规则在控制层。中介层只负责按条件装载、把状态标签写成数据库里的中文，以及在一个事务里保存。实体、基础层和界面都不判断「能不能上架」或「能不能核销」。

## 环境

- JDK 17 或 21（编译目标是 17）
- Maven 3.8 或更高
- 演示界面时需要本机 MySQL 8.0.16 或更高（用了 `CHECK` 约束）。**编译和 `mvn test` 不需要 MySQL**

## 构建和测试

在项目根目录执行：

```text
mvn test
```

测试覆盖架构依赖、Identity Map、Unit of Work、配置解析，以及闭环、超时、代取，还有批量入库、拦截退回、破损丢失、审计和日报。这些测试都使用内存仓储，不连接数据库。

## 配置数据库并演示

1. 安装并启动 MySQL。
2. 编辑项目根目录的 `config/database.properties`：

```properties
db.host=localhost
db.port=3306
db.name=campus_parcel
db.user=CHANGE_ME
db.password=CHANGE_ME
```

把 `db.user` 和 `db.password` 的 `CHANGE_ME` 换成你自己的 MySQL 账号和口令。不要把真实口令写进 Java 源码。`src/main/resources/database.properties` 是打进程序的模板，根目录的配置优先于它。账号或口令仍是 `CHANGE_ME` 时，程序会说明原因并且**不连接**。

3. 建库建表。若上一迭代已经建过库，请重新执行，因为 `pickup_record.staff_id` 已改为可空。重复执行会删表重建，已有数据会丢失。

命令提示符：

```text
mysql -u root -p < sql/schema.sql
mysql -u root -p campus_parcel < sql/seed-demo.sql
```

PowerShell：

```text
Get-Content sql\schema.sql -Raw -Encoding utf8 | mysql -u root -p
Get-Content sql\seed-demo.sql -Raw -Encoding utf8 | mysql -u root -p campus_parcel
```

`sql/seed-demo.sql` 可以重复执行。它放入：

| 身份 | 编号 | 口令 | 说明 |
| --- | --- | --- | --- |
| 工作人员 陈站务 | 工号 `S001` | `staff123` | 驿站员 |
| 学生 李明 | 学号 `20210001` | `student123` | 计算机学院 |
| 学生 王芳 | 学号 `20210002` | `student123` | 计算机学院，代取演示；口令摘要与李明相同 |
| 货架 | `A-01`、`B-01` |  | 各 20 个位置，状态为可用 |

重新执行种子后，李明的待取列表里会有 `YT2101`（拦截演示）和 `YT2102`（破损演示）。`YT1001` 仍留给上面的现场闭环。批量入库请用尚未出现过的运单号，例如 `YT3001` 起。

4. 在项目根目录启动界面。IDE 的工作目录也要设成项目根目录。

```text
mvn exec:java
```

或打包后：

```text
mvn package
java -jar target/post-station-master-1.0.0-SNAPSHOT.jar
```

5. 窗口显示已连接后，按这个顺序演示：

- 选「工作人员」，编号 `S001`，口令 `staff123`。
- 运单号 `YT1001`，学号 `20210001`，快递公司 `顺丰`，货架 `A-01`。依次按「入库」「上架」「生成取件码」「发送到件通知」。记下取件码。
- 「退出」。选「学生」，编号 `20210001`，口令 `student123`。
- 待取列表里应有 `YT1001`，通知正文里有货架和取件码。取件码框是空的。
- 先输入一个错误的取件码，按「核销」。应提示「取件码不正确。」，包裹仍在列表里。
- 再输入正确的取件码。状态变为已取，列表不再显示这件。

同一运单不能入库两次。未上架不能生成取件码。未到「待取」不能发通知，也不能核销。已经取走的再核销会被拒绝。

工作人员页还有「批量入库」「拦截退回」「破损丢失」「审计查询」「日报报表」页签。演示拦截可用 `YT2101`，破损可用 `YT2102`，批量入库用尚未出现过的运单号，例如 `YT3001` 起。

## 包结构

包名按教材放在顶层，没有再套一层机构域名。

| 包 | 前缀 | 这一迭代的职责 |
| --- | --- | --- |
| `presentation` | `P` | `PMain` 与 Swing 界面。`main` 在这一层 |
| `control` | `C` | 登录、入库（含批量）、上架、取件码、通知、核销、超时提醒、代取、拦截退回、破损丢失、审计查询、日报的规则 |
| `domain.mediator` | `M` | `MMediator` 实现 `IAStationStore`，以及 Data Mapper、Identity Map、Unit of Work |
| `domain.entity` | `E` | 十个实体。只有数据，没有数据库调用，也没有用例规则 |
| `foundation` | `F` | 读取配置、JDBC 连接、事务、SQL 文本、结果行 |
| `acquaintance` | `IA` | 实体接口、`IAStationStore`、状态枚举、跨层常量 |

界面只创建 `CSession`。`CSession` 在控制层持有同一个 `MMediator`，所以上架能看见刚刚入库的包裹。控制层通过 `IAStationStore` 装载和保存，不导入具体的 `E*` 类，也不访问 `foundation`。

## 允许的依赖

依赖只能向下。向上只通过 `acquaintance` 里的接口。本迭代新增的 `IAStationStore` 没有改变这些方向。

```text
presentation → control → domain.mediator → domain.entity
                                      \→ foundation
presentation、control、mediator、entity 都可以依赖 acquaintance
foundation 不依赖任何其他架构包
```

明确禁止：

- 表示层依赖中介层、实体层、基础层
- 控制层依赖基础层，或依赖具体 `E*` 类
- 实体层依赖中介层或基础层
- 中介层依赖表示层或控制层
- 表示层、控制层、实体层、中介层、acquaintance 使用 `java.sql` 或 MySQL 驱动

SQL 字符串全部在 `foundation.FSql`。数据映射器只做列和字段的对应。`MMediator.commit()` 用一个 JDBC 事务包住 Unit of Work 的插入、更新和删除。

这些规则写在 `src/test/java/architecture/ArchitectureRulesTest.java`。违反时 `mvn test` 会失败。

分层图（允许的依赖与上一迭代相同）：

![PCMEF+ 分层与允许的依赖](docs/pcemf-layers.png)

关系写在 `docs/pcemf-layers.puml`，按固定位置画好的矢量图是 `docs/pcemf-layers.svg`（上图由它导出）。没有画全量类图。

学生取件核销的调用顺序（与 `CCheckout.checkout` 的实现一致）：

![学生取件核销](docs/checkout-sequence.png)

源文件是 `docs/checkout-sequence.puml`。界面经 `PStudentPanel` 调用 `CCheckout`；中介层按运单号装载 `EParcel` 并以 `IAParcel` 交回控制层；校验失败时抛出 `CRuleException` 且不提交；通过时在同一个事务里插入取件记录并更新包裹和货架，再回到界面。

## 本迭代的架构决定

- 用例规则放在已有的 `CLogin`、`CInbound`、`CShelf`、`CPickupCode`、`CNotice`、`CCheckout`、`COverdue`、`CProxyPickup`，以及本迭代补齐的 `CInterceptReturn`、`CDamageLost`、`CAudit`、`CReport`，没有另起一套控制器。先校验，再改对象，最后提交一次。拒绝的操作不会把状态改掉。批量入库走 `CInbound.receiveBatch`。`COverdue` 只把「待取」且 `due_at` 已过的包裹改为「超时」，并插入一封超时通知。是否到期由控制层判断，中介层只按状态装载。`CProxyPickup` 负责申请、审核、取消和代取完成；本人核销成功时，`CCheckout` 把该包裹上未完成的代取申请改为「已取消」。
- 控制层依赖 `IAStationStore`，不依赖具体实体。只有 `CSession` 创建 `MMediator`。测试用内存实现替换这个端口，所以 `mvn test` 不需要 MySQL。
- 中介层仍不是一个包办一切的 Broker。查询只负责装载并走 Identity Map；状态中文与枚举的对应是持久化细节，不是业务规则。
- 学生自己核销时 `pickup_record.staff_id` 为空，不造一个假的工作人员。
- 取件码用 `SecureRandom` 生成 6 位数字，并避开已经占用的码。保留天数为 3，写在 `CPickupCode`。
- 工作人员角色的列名仍是 `staff_role`，因为 `ROLE` 在 MySQL 8 里是保留字。
- 配置里的用户名或口令只要还有 `CHANGE_ME`，启动检查就不会调用 JDBC。
