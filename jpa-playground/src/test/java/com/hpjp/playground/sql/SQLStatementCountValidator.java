/*
 * Adapté de SQLStatementCountValidator de Vlad Mihalcea
 * (repo high-performance-java-persistence, module core), sous licence Apache 2.0.
 */
package com.hpjp.playground.sql;

import net.ttddyy.dsproxy.QueryCount;
import net.ttddyy.dsproxy.QueryCountHolder;

/**
 * Vérifie le nombre de requêtes SQL réellement envoyées à la base.
 * <p>
 * Fonctionne avec une DataSource enveloppée par datasource-proxy en mode {@code countQuery()}
 * (voir {@link DataSourceProxyConfiguration}) : chaque requête exécutée incrémente un compteur
 * par type (SELECT, INSERT, UPDATE, DELETE), stocké dans {@link QueryCountHolder}.
 * Le compteur est attaché au thread courant, ce qui convient à un test JUnit mono-thread.
 * <p>
 * Usage : {@code reset()}, puis le code à tester, puis {@code assertXxxCount(n)}.
 */
public final class SQLStatementCountValidator {

    private SQLStatementCountValidator() {
    }

    /** Remet tous les compteurs à zéro. */
    public static void reset() {
        QueryCountHolder.clear();
    }

    /** Compteurs cumulés depuis le dernier reset (toutes DataSources confondues). */
    public static QueryCount current() {
        return QueryCountHolder.getGrandTotal();
    }

    public static void assertSelectCount(long expected) {
        check("SELECT", expected, current().getSelect());
    }

    public static void assertInsertCount(long expected) {
        check("INSERT", expected, current().getInsert());
    }

    public static void assertUpdateCount(long expected) {
        check("UPDATE", expected, current().getUpdate());
    }

    public static void assertDeleteCount(long expected) {
        check("DELETE", expected, current().getDelete());
    }

    private static void check(String type, long expected, long recorded) {
        if (expected != recorded) {
            throw new AssertionError(
                "Expected %d %s statement(s) but recorded %d".formatted(expected, type, recorded)
            );
        }
    }
}
