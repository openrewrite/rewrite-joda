/*
 * Copyright 2024 the original author or authors.
 * <p>
 * Licensed under the Moderne Source Available License (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * <p>
 * https://docs.moderne.io/licensing/moderne-source-available-license
 * <p>
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.openrewrite.java.joda.time;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.openrewrite.DocumentExample;
import org.openrewrite.InMemoryExecutionContext;
import org.openrewrite.java.JavaParser;
import org.openrewrite.test.RecipeQualityValidation;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.java.Assertions.java;

@Execution(ExecutionMode.SAME_THREAD)
class JodaTimeRecipeTest implements RewriteTest {
    @Override
    public void defaults(RecipeSpec spec) {
        spec
                .recipe(new NoJodaTime(null))
                .parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(), "joda-time-2"));
    }

    @DocumentExample
    @Test
    void migrateSafeVariable() {
        //language=java
        rewriteRun(
                java(
                        """
                                import org.joda.time.DateTime;

                                class A {
                                    public void foo() {
                                        DateTime dt = new DateTime();
                                        dt.toDateTime().toString();
                                    }
                                }
                                """,
                        """
                                import java.time.ZonedDateTime;

                                class A {
                                    public void foo() {
                                        ZonedDateTime dt = ZonedDateTime.now();
                                        dt.toString();
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void changeClassVariable() {
        // not supported yet
        //language=java
        rewriteRun(
                java(
                        """
                                import org.joda.time.DateTime;

                                class A {
                                    public void foo() {
                                        DateTime dt = new DateTime();
                                        dt.toDateTime().toString();
                                        new B().dateTime.toDateTime().toString();
                                    }

                                    public static class B {
                                        DateTime dateTime = new DateTime();
                                    }
                                }
                                """,
                        """
                                import java.time.ZonedDateTime;

                                class A {
                                    public void foo() {
                                        ZonedDateTime dt = ZonedDateTime.now();
                                        dt.toString();
                                        new B().dateTime.toString();
                                    }

                                    public static class B {
                                        ZonedDateTime dateTime = ZonedDateTime.now();
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void methodParamMigrationAcrossClassBoundary() {
        //language=java
        rewriteRun(
                java(
                        """
                                import org.joda.time.DateTime;

                                class A {
                                    public void foo() {
                                        new B().print(new DateTime());
                                        new B().dateTime.toString();
                                    }
                                }

                                class B {
                                    DateTime dateTime = new DateTime();
                                    public void print(DateTime dateTime) {
                                        dateTime.toString();
                                    }
                                }
                                """,
                        """
                                import java.time.ZonedDateTime;

                                class A {
                                    public void foo() {
                                        new B().print(ZonedDateTime.now());
                                        new B().dateTime.toString();
                                    }
                                }

                                class B {
                                    ZonedDateTime dateTime = ZonedDateTime.now();
                                    public void print(ZonedDateTime dateTime) {
                                        dateTime.toString();
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void noUnsafeVar() {
        //language=java
        rewriteRun(
                java(
                        """
                                import org.joda.time.DateTime;
                                import org.joda.time.DateTimeZone;
                                import java.util.Date;

                                class A {
                                    public void foo(String city) {
                                       DateTimeZone dtz;
                                        if ("london".equals(city)) {
                                            dtz = DateTimeZone.forID("Europe/London");
                                        } else {
                                            dtz = DateTimeZone.forID("America/New_York");
                                        }
                                        DateTime dt = new DateTime(dtz);
                                        print(dt.toDate());
                                    }
                                    private void print(Date date) {
                                        date.toString();
                                    }
                                }
                                """,
                        """
                                import java.time.ZoneId;
                                import java.time.ZonedDateTime;
                                import java.util.Date;

                                class A {
                                    public void foo(String city) {
                                       ZoneId dtz;
                                        if ("london".equals(city)) {
                                            dtz = ZoneId.of("Europe/London");
                                        } else {
                                            dtz = ZoneId.of("America/New_York");
                                        }
                                        ZonedDateTime dt = ZonedDateTime.now(dtz);
                                        print(Date.from(dt.toInstant()));
                                    }
                                    private void print(Date date) {
                                        date.toString();
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void localVarUsedReferencedInReturnStatement() {
        // language=java
        rewriteRun(
                java(
                        """
                                import org.joda.time.DateTime;
                                import org.joda.time.DateTimeZone;

                                 class A {
                                     public DateTime foo(String city) {
                                         DateTimeZone dtz;
                                         if ("london".equals(city)) {
                                             dtz = DateTimeZone.forID("Europe/London");
                                         } else {
                                             dtz = DateTimeZone.forID("America/New_York");
                                         }
                                         DateTime dt = new DateTime(dtz);
                                         return dt.plus(2);
                                     }
                                }
                                """,
                        """
                                import java.time.Duration;
                                import java.time.ZoneId;
                                import java.time.ZonedDateTime;

                                class A {
                                     public ZonedDateTime foo(String city) {
                                         ZoneId dtz;
                                         if ("london".equals(city)) {
                                             dtz = ZoneId.of("Europe/London");
                                         } else {
                                             dtz = ZoneId.of("America/New_York");
                                         }
                                         ZonedDateTime dt = ZonedDateTime.now(dtz);
                                         return dt.plus(Duration.ofMillis(2));
                                     }
                                }
                                """
                )
        );
    }

    @Test
    void migrateSafeMethodParam() {
        //language=java
        rewriteRun(
                java(
                        """
                                import org.joda.time.DateTime;

                                class A {
                                    public void foo() {
                                        new Bar().bar(new DateTime());
                                    }

                                    private static class Bar {
                                        public void bar(DateTime dt) {
                                            dt.getMillis();
                                        }
                                    }
                                }
                                """,
                        """
                                import java.time.ZonedDateTime;

                                class A {
                                    public void foo() {
                                        new Bar().bar(ZonedDateTime.now());
                                    }

                                    private static class Bar {
                                        public void bar(ZonedDateTime dt) {
                                            dt.toInstant().toEpochMilli();
                                        }
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void migrateMethodWithVariableParams() {
        //language=java
        rewriteRun(
                java(
                        """
                                import org.joda.time.DateTime;

                                class A {
                                    public void foo() {
                                        DateTime bar = new Bar().bar(0, new DateTime(), new DateTime());
                                    }

                                    private static class Bar {
                                        public DateTime bar(int index, DateTime... dt) {
                                            return dt[index];
                                        }
                                    }
                                }
                                """,
                        """
                                import java.time.ZonedDateTime;

                                class A {
                                    public void foo() {
                                        ZonedDateTime bar = new Bar().bar(0, ZonedDateTime.now(), ZonedDateTime.now());
                                    }

                                    private static class Bar {
                                        public ZonedDateTime bar(int index, ZonedDateTime... dt) {
                                            return dt[index];
                                        }
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void migrationWithRecord() {
        //language=java
        rewriteRun(
                java(
                        """
                                import org.joda.time.DateTime;

                                record A(String x) {
                                    public void foo() {
                                        new Bar().bar(new DateTime());
                                    }

                                    private static class Bar {
                                        public void bar(DateTime dt) {
                                            dt.getMillis();
                                        }
                                    }
                                }
                                """,
                        """
                                import java.time.ZonedDateTime;

                                record A(String x) {
                                    public void foo() {
                                        new Bar().bar(ZonedDateTime.now());
                                    }

                                    private static class Bar {
                                        public void bar(ZonedDateTime dt) {
                                            dt.toInstant().toEpochMilli();
                                        }
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void migrateMethodWithSafeReturnExpression() {
        //language=java
        rewriteRun(
                // ChangeType renames the types in a call's Joda-Time method but keeps the method, such as plusDays(int)
                spec -> spec.recipeQualityValidation(RecipeQualityValidation.builder().parserTypedTrees(false).build()),
                java(
                        """
                                import org.joda.time.DateTime;
                                import org.joda.time.Interval;

                                class A {
                                    public DateTime foo(DateTime dt) {
                                        Interval interval = new Interval(dt, dt.plusDays(1));
                                        return interval.getEnd();
                                    }

                                    private static class Bar {
                                        public void bar(DateTime dt) {
                                            DateTime d = foo(dt);
                                            d.getMillis();
                                        }
                                    }
                                }
                                """,
                        """
                                import org.threeten.extra.Interval;

                                import java.time.ZoneId;
                                import java.time.ZonedDateTime;

                                class A {
                                    public ZonedDateTime foo(ZonedDateTime dt) {
                                        Interval interval = Interval.of(dt.toInstant(), dt.plusDays(1).toInstant());
                                        return interval.getEnd().atZone(ZoneId.systemDefault());
                                    }

                                    private static class Bar {
                                        public void bar(ZonedDateTime dt) {
                                            ZonedDateTime d = foo(dt);
                                            d.toInstant().toEpochMilli();
                                        }
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void migrateMethodWithReturnExpressionAndParam() {
        //language=java
        rewriteRun(
                // ChangeType renames the types in a call's Joda-Time method but keeps the method, such as plusDays(int)
                spec -> spec.recipeQualityValidation(RecipeQualityValidation.builder().parserTypedTrees(false).build()),
                java(
                        """
                                import org.joda.time.DateTime;
                                import org.joda.time.Interval;

                                class A {
                                    public DateTime foo(DateTime dt) {
                                        DateTime d = dt.toDateMidnight();
                                        DateTime d2 = DateTime.now();
                                        Interval interval = new Interval(d2, d2.plusDays(1));
                                        return interval.getEnd();
                                    }

                                    private static class Bar {
                                        public void bar() {
                                            DateTime d = foo(new DateTime());
                                            d.getMillis();
                                        }
                                    }
                                }
                                """,
                        """
                                import org.threeten.extra.Interval;

                                import java.time.ZoneId;
                                import java.time.ZonedDateTime;

                                class A {
                                    public ZonedDateTime foo(ZonedDateTime dt) {
                                        ZonedDateTime d = dt.toLocalDate().atStartOfDay(dt.getZone());
                                        ZonedDateTime d2 = ZonedDateTime.now();
                                        Interval interval = Interval.of(d2.toInstant(), d2.plusDays(1).toInstant());
                                        return interval.getEnd().atZone(ZoneId.systemDefault());
                                    }

                                    private static class Bar {
                                        public void bar() {
                                            ZonedDateTime d = foo(ZonedDateTime.now());
                                            d.toInstant().toEpochMilli();
                                        }
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void migrateMethodParam() {
        //language=java
        rewriteRun(
                java(
                        """
                                import org.joda.time.DateTime;

                                class A {
                                    public void foo() {
                                        new Bar().bar(new DateTime());
                                    }

                                    private static class Bar {
                                        public void bar(DateTime dt) {
                                            dt.toDateMidnight();
                                        }
                                    }
                                }
                                """,
                        """
                                import java.time.ZonedDateTime;

                                class A {
                                    public void foo() {
                                        new Bar().bar(ZonedDateTime.now());
                                    }

                                    private static class Bar {
                                        public void bar(ZonedDateTime dt) {
                                            dt.toLocalDate().atStartOfDay(dt.getZone());
                                        }
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void migrateMethodInvocation() {
        //language=java
        rewriteRun(
                java(
                        """
                                import org.joda.time.Interval;

                                class A {
                                    private Query query = new Query();
                                    public void foo() {
                                        query.interval().getEndMillis();
                                    }
                                    static class Query {
                                        private Interval interval;

                                        public Interval interval() {
                                            return interval;
                                        }
                                    }
                                }
                                """,
                        """
                                import org.threeten.extra.Interval;

                                class A {
                                    private Query query = new Query();
                                    public void foo() {
                                        query.interval().getEnd().toEpochMilli();
                                    }

                                    static class Query {
                                        private Interval interval;

                                        public Interval interval() {
                                            return interval;
                                        }
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void lambdaVarDeclaration() {
        //language=java
        rewriteRun(
                java(
                        """
                                import org.joda.time.DateTime;
                                import java.util.List;
                                import java.util.ArrayList;

                                class A {
                                    public void foo() {
                                        List<Long> list = new ArrayList<>();
                                        list.add(100L);
                                        list.add(200L);
                                          list.forEach(millis -> {
                                              new DateTime().withMillis(millis);
                                          });
                                    }
                                }
                                """,
                        """
                                import java.time.Instant;
                                import java.time.ZonedDateTime;
                                import java.util.List;
                                import java.util.ArrayList;

                                class A {
                                    public void foo() {
                                        List<Long> list = new ArrayList<>();
                                        list.add(100L);
                                        list.add(200L);
                                          list.forEach(millis -> {
                                              ZonedDateTime.ofInstant(Instant.ofEpochMilli(millis), ZonedDateTime.now().getZone());
                                          });
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void methodInvocationWithStaticImport() {
        //language=java
        rewriteRun(
                java(
                        """
                                import static org.joda.time.DateTime.now;

                                class A {
                                    public void foo() {
                                        now();
                                    }
                                }
                                """,
                        """
                                import java.time.ZonedDateTime;

                                class A {
                                    public void foo() {
                                        ZonedDateTime.now();
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void migrateWithMethodReferenceInComment() {
        //language=java
        rewriteRun(
                java(
                        """
                                import org.joda.time.DateTime;

                                class A {
                                    public void foo() {
                                        /**
                                         * some method reference in comment
                                         * {@link java.util.List#add(DateTime)}
                                         */
                                        new DateTime();
                                    }
                                }
                                """,
                        """
                                import java.time.ZonedDateTime;

                                class A {
                                    public void foo() {
                                        /**
                                         * some method reference in comment
                                         * {@link java.util.List#add(DateTime)}
                                         */
                                        ZonedDateTime.now();
                                    }
                                }
                                """
                )
        );
    }
}
