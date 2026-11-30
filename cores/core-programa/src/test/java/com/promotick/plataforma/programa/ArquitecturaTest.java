package com.promotick.plataforma.programa;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.domain.JavaMethodCall;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.Set;

import static com.tngtech.archunit.core.domain.JavaModifier.PROTECTED;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

/**
 * Las secciones «Capas» y «Reglas» de cores/CLAUDE.md, una regla por línea. Las líneas que ArchUnit no puede
 * comprobar (lecturas readOnly, X-UIRequest, ProblemDetail, Idempotency-Key, base de datos, secretos) las cubren
 * las pruebas de API y de seguridad o quedan fuera.
 */
@AnalyzeClasses(packages = "com.promotick.plataforma.programa", importOptions = ImportOption.DoNotIncludeTests.class)
class ArquitecturaTest {

    private static final String RAIZ = "com.promotick.plataforma.programa";
    private static final String GENERADO = RAIZ + ".api.generado..";

    private static final DescribedPredicate<JavaClass> PROPIAS =
            DescribedPredicate.not(JavaClass.Predicates.resideInAPackage(GENERADO));

    // 1 · «Un paquete por Core con cuatro capas: api → aplicacion → dominio y persistencia.»
    @ArchTest
    static final ArchRule capas = layeredArchitecture().consideringOnlyDependenciesInLayers()
            .layer("api").definedBy(RAIZ + ".api..")
            .layer("aplicacion").definedBy(RAIZ + ".aplicacion..")
            .layer("dominio").definedBy(RAIZ + ".dominio..")
            .layer("persistencia").definedBy(RAIZ + ".persistencia..")
            .whereLayer("api").mayNotBeAccessedByAnyLayer()
            .whereLayer("aplicacion").mayOnlyBeAccessedByLayers("api")
            .whereLayer("persistencia").mayOnlyBeAccessedByLayers("aplicacion")
            .whereLayer("dominio").mayOnlyBeAccessedByLayers("aplicacion", "persistencia", "api")
            .because("cores/CLAUDE.md, Capas: «Un paquete por Core con cuatro capas: api → aplicacion → dominio y "
                    + "persistencia.»");

    // 2 · «dominio: reglas de negocio en Java puro (enum, record), sin Spring ni JPA.»
    @ArchTest
    static final ArchRule dominioSinSpringNiJpa = noClasses().that().resideInAPackage(RAIZ + ".dominio..")
            .should().dependOnClassesThat()
            .resideInAnyPackage("org.springframework..", "jakarta.persistence..", "org.hibernate..")
            .because("cores/CLAUDE.md, Capas: «dominio: reglas de negocio en Java puro (enum, record), sin Spring "
                    + "ni JPA.»");

    // 3 · Ídem: el dominio no depende de otra capa del Core.
    @ArchTest
    static final ArchRule dominioSinOtrasCapas = noClasses().that().resideInAPackage(RAIZ + ".dominio..")
            .should().dependOnClassesThat()
            .resideInAnyPackage(RAIZ + ".api..", RAIZ + ".aplicacion..", RAIZ + ".persistencia..")
            .because("cores/CLAUDE.md, Capas: «dominio: reglas de negocio en Java puro (enum, record), sin Spring "
                    + "ni JPA.»");

    // 4 · «aplicacion: un @Service por caso de uso»
    @ArchTest
    static final ArchRule serviciosAnotados = classes().that().resideInAPackage(RAIZ + ".aplicacion..")
            .and().haveSimpleNameEndingWith("Service")
            .should().beAnnotatedWith(Service.class)
            .because("cores/CLAUDE.md, Capas: «aplicacion: un @Service por caso de uso»");

    // 5 · «…devuelve un record propio, no la entidad.»
    @ArchTest
    static final ArchRule serviciosNoDevuelvenEntidades = noMethods().that().arePublic()
            .and().areDeclaredInClassesThat().areAnnotatedWith(Service.class)
            .should().haveRawReturnType(DescribedPredicate.describe("una @Entity",
                    (JavaClass tipo) -> tipo.isAnnotatedWith(Entity.class)))
            .because("cores/CLAUDE.md, Capas: «aplicacion: un @Service por caso de uso; usa repositorios y dominio "
                    + "y devuelve un record propio, no la entidad.»");

    // 6 · «api: … nunca toca repositorios ni devuelve entidades.»
    @ArchTest
    static final ArchRule apiSinPersistencia = noClasses().that().resideInAPackage(RAIZ + ".api..")
            .should().dependOnClassesThat().resideInAPackage(RAIZ + ".persistencia..")
            .because("cores/CLAUDE.md, Capas: «api: el controlador … nunca toca repositorios ni devuelve "
                    + "entidades.»");

    // 7 · «api: el controlador implementa la interfaz generada»
    @ArchTest
    static final ArchRule controladorImplementaGenerada = classes().that().areAnnotatedWith(RestController.class)
            .should().implement(DescribedPredicate.describe("una interfaz de " + GENERADO,
                    (JavaClass i) -> i.getPackageName().startsWith(RAIZ + ".api.generado")))
            .because("cores/CLAUDE.md, Capas: «api: el controlador implementa la interfaz generada, sólo llama al "
                    + "servicio y traduce su record al modelo generado»");

    // 8 · «persistencia: entidades sin setters»
    @ArchTest
    static final ArchRule entidadesSinSetters = noMethods().that().areDeclaredInClassesThat()
            .areAnnotatedWith(Entity.class).and().arePublic()
            .should().haveNameStartingWith("set")
            .because("cores/CLAUDE.md, Capas: «persistencia: entidades sin setters»");

    // 9 · «constructor protected vacío «Para JPA»»
    @ArchTest
    static final ArchRule entidadesConConstructorProtegido = classes().that().areAnnotatedWith(Entity.class)
            .should(new ArchCondition<>("tener un constructor protected sin argumentos") {
                @Override
                public void check(JavaClass clase, ConditionEvents eventos) {
                    boolean tiene = clase.getConstructors().stream().anyMatch(
                            c -> c.getRawParameterTypes().isEmpty() && c.getModifiers().contains(PROTECTED));
                    eventos.add(new SimpleConditionEvent(clase, tiene,
                            clase.getName() + (tiene ? " tiene" : " no tiene") + " constructor protected vacío"));
                }
            })
            .because("cores/CLAUDE.md, Capas: «persistencia: … constructor protected vacío «Para JPA»»");

    // 10 · «@Table/@Column en snake_case» (la anotación; el formato no se comprueba)
    @ArchTest
    static final ArchRule entidadesConTabla = classes().that().areAnnotatedWith(Entity.class)
            .should().beAnnotatedWith(Table.class)
            .because("cores/CLAUDE.md, Capas: «persistencia: … @Table/@Column en snake_case»");

    // 11 · «enums EnumType.STRING»
    @ArchTest
    static final ArchRule enumsComoTexto = fields().that().areDeclaredInClassesThat().areAnnotatedWith(Entity.class)
            .and(DescribedPredicate.describe("de tipo enum", (JavaField f) -> f.getRawType().isEnum()))
            .should(new ArchCondition<>("llevar @Enumerated(EnumType.STRING)") {
                @Override
                public void check(JavaField campo, ConditionEvents eventos) {
                    boolean ok = campo.tryGetAnnotationOfType(Enumerated.class)
                            .map(e -> e.value() == EnumType.STRING).orElse(false);
                    eventos.add(new SimpleConditionEvent(campo, ok, campo.getFullName()
                            + (ok ? " usa" : " no usa") + " @Enumerated(EnumType.STRING)"));
                }
            })
            .allowEmptyShould(true)
            .because("cores/CLAUDE.md, Capas: «persistencia: … enums EnumType.STRING»");

    // 12 · «repositorios JpaRepository»
    @ArchTest
    static final ArchRule repositoriosJpa = classes().that().resideInAPackage(RAIZ + ".persistencia..")
            .and().haveSimpleNameEndingWith("Repository")
            .should().beAssignableTo(JpaRepository.class)
            .because("cores/CLAUDE.md, Capas: «persistencia: … repositorios JpaRepository»");

    // 13 · «Lo propio, en español: <Caso>Service, <Situación>Exception»
    @ArchTest
    static final ArchRule excepcionesPropias = classes().that(PROPIAS).and().areAssignableTo(Exception.class)
            .should().haveSimpleNameEndingWith("Exception")
            .because("cores/CLAUDE.md, Capas: «Lo propio, en español: <Caso>Service, <Situación>Exception; lo "
                    + "generado desde el contrato queda en inglés.»");

    // 14a · «Inyección por constructor … sin @Autowired.»
    @ArchTest
    static final ArchRule sinAutowired = noFields().should().beAnnotatedWith(Autowired.class)
            .because("cores/CLAUDE.md, Reglas: «Inyección por constructor con campos final; sin @Autowired.»");

    // 14b · «… con campos final»
    @ArchTest
    static final ArchRule camposFinales = fields().that().areDeclaredInClassesThat(
                    DescribedPredicate.describe("beans de Spring", (JavaClass c) ->
                            c.isAnnotatedWith(Service.class) || c.isAnnotatedWith(RestController.class)
                                    || c.isAnnotatedWith(RestControllerAdvice.class)
                                    || c.isMetaAnnotatedWith(Component.class)))
            .and().areNotStatic()
            .should().beFinal()
            .because("cores/CLAUDE.md, Reglas: «Inyección por constructor con campos final; sin @Autowired.»");

    // 15a · «"Ahora" sale del Clock inyectado, nunca de Instant.now() sin reloj»
    @ArchTest
    static final ArchRule ahoraDelReloj = noClasses().should(new ArchCondition<>("llamar a now() sin reloj") {
        private final Set<String> tipos = Set.of(Instant.class.getName(), LocalDateTime.class.getName(),
                LocalDate.class.getName(), ZonedDateTime.class.getName());

        @Override
        public void check(JavaClass clase, ConditionEvents eventos) {
            for (JavaMethodCall llamada : clase.getMethodCallsFromSelf()) {
                if (llamada.getName().equals("now") && llamada.getTarget().getRawParameterTypes().isEmpty()
                        && tipos.contains(llamada.getTargetOwner().getName())) {
                    eventos.add(SimpleConditionEvent.satisfied(llamada, llamada.getDescription()));
                }
            }
        }
    }).because("cores/CLAUDE.md, Reglas: «\"Ahora\" sale del Clock inyectado, nunca de Instant.now() sin reloj»");

    // 15b · Ídem: el reloj del sistema se crea sólo en RelojConfig.
    @ArchTest
    static final ArchRule relojSoloEnConfig = noClasses().that().doNotHaveFullyQualifiedName(RelojConfig.class.getName())
            .should().callMethodWhere(DescribedPredicate.describe("Clock.system*()",
                    (JavaMethodCall l) -> l.getTargetOwner().isEquivalentTo(Clock.class)
                            && l.getName().startsWith("system")))
            .because("cores/CLAUDE.md, Reglas: «\"Ahora\" sale del Clock inyectado, nunca de Instant.now() sin "
                    + "reloj»");

    // 16 · «Configuración propia bajo promotick.*, en un record @ConfigurationProperties.»
    @ArchTest
    static final ArchRule configuracionEnRecord = classes().that().areAnnotatedWith(ConfigurationProperties.class)
            .should().beRecords()
            .andShould(new ArchCondition<>("tener un prefijo promotick.*") {
                @Override
                public void check(JavaClass clase, ConditionEvents eventos) {
                    ConfigurationProperties p = clase.getAnnotationOfType(ConfigurationProperties.class);
                    String prefijo = !p.prefix().isEmpty() ? p.prefix() : p.value();
                    boolean ok = prefijo.startsWith("promotick.");
                    eventos.add(new SimpleConditionEvent(clase, ok,
                            clase.getName() + " usa el prefijo «" + prefijo + "»"));
                }
            })
            .because("cores/CLAUDE.md, Reglas: «Configuración propia bajo promotick.*, en un record "
                    + "@ConfigurationProperties.»");
}
