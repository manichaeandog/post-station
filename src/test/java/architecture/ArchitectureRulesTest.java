package architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * 把 PCMEF+ 的依赖方向写成会失败的测试。
 * 表示层和控制层不能碰基础层或具体实体；实体不能依赖中介层或基础层。
 */
@AnalyzeClasses(
        packages = {"presentation", "control", "domain", "foundation", "acquaintance"},
        importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureRulesTest {
    private static final String[] PRESENTATION = {"presentation", "presentation.."};
    private static final String[] CONTROL = {"control", "control.."};
    private static final String[] ENTITY = {"domain.entity", "domain.entity.."};
    private static final String[] MEDIATOR = {"domain.mediator", "domain.mediator.."};
    private static final String[] FOUNDATION = {"foundation", "foundation.."};
    private static final String[] ACQUAINTANCE = {"acquaintance", "acquaintance.."};
    private static final String[] JDBC = {"java.sql..", "javax.sql..", "com.mysql.."};

    @ArchTest
    static final ArchRule presentation_does_not_depend_on_foundation =
            noClasses().that().resideInAnyPackage(PRESENTATION)
                    .should().dependOnClassesThat().resideInAnyPackage(FOUNDATION)
                    .because("表示层只能依赖控制层和 acquaintance");

    @ArchTest
    static final ArchRule presentation_does_not_depend_on_mediator =
            noClasses().that().resideInAnyPackage(PRESENTATION)
                    .should().dependOnClassesThat().resideInAnyPackage(MEDIATOR)
                    .because("表示层不能越过控制层访问中介层");

    @ArchTest
    static final ArchRule presentation_does_not_depend_on_entities =
            noClasses().that().resideInAnyPackage(PRESENTATION)
                    .should().dependOnClassesThat().resideInAnyPackage(ENTITY)
                    .because("界面不能导入具体的 E* 实体");

    @ArchTest
    static final ArchRule control_does_not_depend_on_foundation =
            noClasses().that().resideInAnyPackage(CONTROL)
                    .should().dependOnClassesThat().resideInAnyPackage(FOUNDATION)
                    .because("控制层不能访问基础层");

    @ArchTest
    static final ArchRule control_does_not_depend_on_concrete_entities =
            noClasses().that().resideInAnyPackage(CONTROL)
                    .should().dependOnClassesThat().resideInAnyPackage(ENTITY)
                    .because("控制层不能依赖具体的 E* 实体");

    @ArchTest
    static final ArchRule entity_does_not_depend_on_mediator =
            noClasses().that().resideInAnyPackage(ENTITY)
                    .should().dependOnClassesThat().resideInAnyPackage(MEDIATOR)
                    .because("实体层不能依赖中介层");

    @ArchTest
    static final ArchRule entity_does_not_depend_on_foundation =
            noClasses().that().resideInAnyPackage(ENTITY)
                    .should().dependOnClassesThat().resideInAnyPackage(FOUNDATION)
                    .because("实体层不能依赖基础层");

    @ArchTest
    static final ArchRule foundation_does_not_depend_on_upper_layers =
            noClasses().that().resideInAnyPackage(FOUNDATION)
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "presentation", "presentation..",
                            "control", "control..",
                            "domain.entity", "domain.entity..",
                            "domain.mediator", "domain.mediator..",
                            "acquaintance", "acquaintance..")
                    .because("基础层是最底一层，不依赖其他架构包");

    @ArchTest
    static final ArchRule mediator_does_not_depend_on_presentation_or_control =
            noClasses().that().resideInAnyPackage(MEDIATOR)
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "presentation", "presentation..",
                            "control", "control..")
                    .because("中介层不能向上依赖表示层或控制层");

    @ArchTest
    static final ArchRule jdbc_stays_in_foundation =
            noClasses().that().resideInAnyPackage(
                            "presentation", "presentation..",
                            "control", "control..",
                            "domain.entity", "domain.entity..",
                            "domain.mediator", "domain.mediator..",
                            "acquaintance", "acquaintance..")
                    .should().dependOnClassesThat().resideInAnyPackage(JDBC)
                    .because("JDBC 和 MySQL 驱动只能出现在基础层");

    @ArchTest
    static final ArchRule presentation_only_reaches_control_and_acquaintance =
            classes().that().resideInAnyPackage(PRESENTATION)
                    .should().onlyDependOnClassesThat().resideInAnyPackage(
                            "presentation", "presentation..",
                            "control", "control..",
                            "acquaintance", "acquaintance..",
                            "java..", "javax..");

    @ArchTest
    static final ArchRule control_only_reaches_mediator_and_acquaintance =
            classes().that().resideInAnyPackage(CONTROL)
                    .should().onlyDependOnClassesThat().resideInAnyPackage(
                            "control", "control..",
                            "domain.mediator", "domain.mediator..",
                            "acquaintance", "acquaintance..",
                            "java..", "javax..");

    @ArchTest
    static final ArchRule entity_only_reaches_acquaintance =
            classes().that().resideInAnyPackage(ENTITY)
                    .should().onlyDependOnClassesThat().resideInAnyPackage(
                            "domain.entity", "domain.entity..",
                            "acquaintance", "acquaintance..",
                            "java..", "javax..");

    @ArchTest
    static final ArchRule mediator_only_reaches_downward =
            classes().that().resideInAnyPackage(MEDIATOR)
                    .should().onlyDependOnClassesThat().resideInAnyPackage(
                            "domain.mediator", "domain.mediator..",
                            "domain.entity", "domain.entity..",
                            "foundation", "foundation..",
                            "acquaintance", "acquaintance..",
                            "java..", "javax..");

    @ArchTest
    static final ArchRule foundation_is_the_bottom_layer =
            classes().that().resideInAnyPackage(FOUNDATION)
                    .should().onlyDependOnClassesThat().resideInAnyPackage(
                            "foundation", "foundation..",
                            "java..", "javax..",
                            "com.mysql..");

    @ArchTest
    static final ArchRule acquaintance_has_no_layer_dependency =
            classes().that().resideInAnyPackage(ACQUAINTANCE)
                    .should().onlyDependOnClassesThat().resideInAnyPackage(
                            "acquaintance", "acquaintance..",
                            "java..", "javax..");

    @ArchTest
    static final ArchRule presentation_prefix =
            classes().that().resideInAnyPackage(PRESENTATION).and().areNotAnonymousClasses()
                    .should().haveSimpleNameStartingWith("P");

    @ArchTest
    static final ArchRule control_prefix =
            classes().that().resideInAnyPackage(CONTROL).and().areNotAnonymousClasses()
                    .should().haveSimpleNameStartingWith("C");

    @ArchTest
    static final ArchRule entity_prefix =
            classes().that().resideInAnyPackage(ENTITY).and().areNotAnonymousClasses()
                    .should().haveSimpleNameStartingWith("E");

    @ArchTest
    static final ArchRule mediator_prefix =
            classes().that().resideInAnyPackage(MEDIATOR).and().areNotAnonymousClasses()
                    .should().haveSimpleNameStartingWith("M");

    @ArchTest
    static final ArchRule foundation_prefix =
            classes().that().resideInAnyPackage(FOUNDATION).and().areNotAnonymousClasses()
                    .should().haveSimpleNameStartingWith("F");

    @ArchTest
    static final ArchRule acquaintance_prefix =
            classes().that().resideInAnyPackage(ACQUAINTANCE).and().areNotAnonymousClasses()
                    .should().haveSimpleNameStartingWith("IA");

    @ArchTest
    static final ArchRule main_lives_in_presentation =
            methods().that().haveName("main")
                    .should().beDeclaredInClassesThat().resideInAPackage("presentation")
                    .because("main 位于表示层")
                    .allowEmptyShould(false);
}
