/*
 * WiFiAnalyzer
 * Copyright (C) 2015 - 2026 VREM Software Development <VREMSoftwareDevelopment@gmail.com>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */
package com.vrem.wifianalyzer

import com.tngtech.archunit.base.DescribedPredicate.not
import com.tngtech.archunit.core.domain.JavaClass.Predicates.belongToAnyOf
import com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage
import com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage
import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses
import org.assertj.core.api.Assertions.assertThat
import org.junit.Test

private const val UTIL_PACKAGE = "com.vrem.util.."
private const val APP_PACKAGE = "com.vrem.wifianalyzer.."

class PackageCycleTest {
    private val productionOnly =
        ImportOption { location ->
            !location.contains("UnitTest") &&
                !location.contains("Test.class") &&
                !location.contains("Test$") &&
                !location.contains("Hilt_") &&
                !location.contains("_Factory") &&
                !location.contains("_MembersInjector") &&
                !location.contains("_HiltModules") &&
                !location.contains("_Provide") &&
                !location.contains("Dagger") &&
                !location.contains("hilt_aggregated_deps")
        }

    private val classes = ClassFileImporter().withImportOption(productionOnly).importPackages("com.vrem")

    @Test
    fun utilDependsOnNoAppPackage() {
        val rule =
            noClasses()
                .that()
                .resideInAPackage(UTIL_PACKAGE)
                .should()
                .dependOnClassesThat(
                    resideInAPackage(APP_PACKAGE)
                        .and(not(belongToAnyOf(R::class.java))),
                )

        val actual = rule.evaluate(classes)

        assertThat(actual.hasViolation()).describedAs(actual.failureReport.toString()).isFalse
    }

    @Test
    fun exportDependsOnNoUiOrDiPackages() {
        val rule =
            noClasses()
                .that()
                .resideInAPackage("com.vrem.wifianalyzer.export..")
                .should()
                .dependOnClassesThat(
                    resideInAnyPackage(
                        "com.vrem.wifianalyzer.navigation..",
                        "com.vrem.wifianalyzer.settings..",
                        "com.vrem.wifianalyzer.di..",
                        "com.vrem.wifianalyzer.about..",
                        "com.vrem.wifianalyzer.vendor..",
                        "com.vrem.wifianalyzer.permission..",
                        "com.vrem.wifianalyzer.wifi.scanner..",
                        "com.vrem.wifianalyzer.wifi.shizuku..",
                        "com.vrem.wifianalyzer.wifi.gateway..",
                    ),
                )

        val actual = rule.evaluate(classes)

        assertThat(actual.hasViolation()).describedAs(actual.failureReport.toString()).isFalse
    }

    @Test
    fun gatewayDependsOnNoUiOrOtherFeaturePackages() {
        val rule =
            noClasses()
                .that()
                .resideInAPackage("com.vrem.wifianalyzer.wifi.gateway..")
                .should()
                .dependOnClassesThat(
                    resideInAnyPackage(
                        "com.vrem.wifianalyzer.compose..",
                        "com.vrem.wifianalyzer.navigation..",
                        "com.vrem.wifianalyzer.settings..",
                        "com.vrem.wifianalyzer.di..",
                        "com.vrem.wifianalyzer.export..",
                        "com.vrem.wifianalyzer.wifi.scanner..",
                        "com.vrem.wifianalyzer.wifi.shizuku..",
                    ),
                )

        val actual = rule.evaluate(classes)

        assertThat(actual.hasViolation()).describedAs(actual.failureReport.toString()).isFalse
    }

    @Test
    fun shizukuDependsOnNoUiOrOtherFeaturePackages() {
        val rule =
            noClasses()
                .that()
                .resideInAPackage("com.vrem.wifianalyzer.wifi.shizuku..")
                .should()
                .dependOnClassesThat(
                    resideInAnyPackage(
                        "com.vrem.wifianalyzer.compose..",
                        "com.vrem.wifianalyzer.navigation..",
                        "com.vrem.wifianalyzer.di..",
                        "com.vrem.wifianalyzer.export..",
                        "com.vrem.wifianalyzer.wifi.scanner..",
                        "com.vrem.wifianalyzer.wifi.gateway..",
                    ),
                )

        val actual = rule.evaluate(classes)

        assertThat(actual.hasViolation()).describedAs(actual.failureReport.toString()).isFalse
    }

    @Test
    fun vendorDependsOnNoNavigationOrOtherFeaturePackages() {
        val rule =
            noClasses()
                .that()
                .resideInAPackage("com.vrem.wifianalyzer.vendor..")
                .should()
                .dependOnClassesThat(
                    resideInAnyPackage(
                        "com.vrem.wifianalyzer.navigation..",
                        "com.vrem.wifianalyzer.di..",
                        "com.vrem.wifianalyzer.export..",
                        "com.vrem.wifianalyzer.wifi.scanner..",
                        "com.vrem.wifianalyzer.wifi.gateway..",
                        "com.vrem.wifianalyzer.wifi.shizuku..",
                    ),
                )

        val actual = rule.evaluate(classes)

        assertThat(actual.hasViolation()).describedAs(actual.failureReport.toString()).isFalse
    }

    @Test
    fun vendorModelDependsOnNoUiOrFeaturePackages() {
        val rule =
            noClasses()
                .that()
                .resideInAPackage("com.vrem.wifianalyzer.vendor.model..")
                .should()
                .dependOnClassesThat(
                    resideInAnyPackage(
                        "com.vrem.wifianalyzer.compose..",
                        "com.vrem.wifianalyzer.navigation..",
                        "com.vrem.wifianalyzer.settings..",
                        "com.vrem.wifianalyzer.di..",
                        "com.vrem.wifianalyzer.export..",
                        "com.vrem.wifianalyzer.wifi..",
                    ),
                )

        val actual = rule.evaluate(classes)

        assertThat(actual.hasViolation()).describedAs(actual.failureReport.toString()).isFalse
    }
}
