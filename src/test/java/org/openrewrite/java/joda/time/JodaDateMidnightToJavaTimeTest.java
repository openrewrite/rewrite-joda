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
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.java.Assertions.java;

@Execution(ExecutionMode.SAME_THREAD)
class JodaDateMidnightToJavaTimeTest implements RewriteTest {
    @Override
    public void defaults(RecipeSpec spec) {
        spec
                .recipe(new NoJodaTime(null))
                .parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(), "joda-time-2", "threeten-extra-1"));
    }

    @DocumentExample
    @Test
    void dateMidnightConstructor() {
        // language=java
        rewriteRun(
                java(
                        """
                                import org.joda.time.DateMidnight;

                                class A {
                                    public void foo() {
                                        new DateMidnight();
                                    }
                                }
                                """,
                        """
                                import java.time.LocalDate;
                                import java.time.ZoneId;

                                class A {
                                    public void foo() {
                                        LocalDate.now().atStartOfDay(ZoneId.systemDefault());
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void dateMidnightNow() {
        // language=java
        rewriteRun(
                java(
                        """
                                import org.joda.time.DateMidnight;

                                class A {
                                    public void foo() {
                                        DateMidnight.now();
                                    }
                                }
                                """,
                        """
                                import java.time.LocalDate;
                                import java.time.ZoneId;

                                class A {
                                    public void foo() {
                                        LocalDate.now().atStartOfDay(ZoneId.systemDefault());
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void dateMidnightFromFields() {
        rewriteRun(
                //language=java
                java(
                        """
                                import org.joda.time.DateMidnight;

                                class A {
                                    DateMidnight spring() {
                                        return new DateMidnight(2012, 3, 20);
                                    }
                                }
                                """,
                        """
                                import java.time.LocalDate;
                                import java.time.ZoneId;
                                import java.time.ZonedDateTime;

                                class A {
                                    ZonedDateTime spring() {
                                        return LocalDate.of(2012, 3, 20).atStartOfDay(ZoneId.systemDefault());
                                    }
                                }
                                """
                )
        );
    }
}
