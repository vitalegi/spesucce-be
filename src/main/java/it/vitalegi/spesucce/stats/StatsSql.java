package it.vitalegi.spesucce.stats;

/**
 * SQL delle statistiche, composto da frammenti riusati. Nessun valore dell'utente viene concatenato: le date sono
 * parametri MyBatis e l'unita' di tempo proviene da {@link Granularity}.
 */
public class StatsSql {

    /** Saldo dell'account {@code a} alla data indicata (espressione SQL). */
    static String balance(String date) {
        return """
                a.initial_balance
                + COALESCE((SELECT SUM(CASE WHEN c.type = 'INCOME' THEN e.amount ELSE -e.amount END)
                            FROM entry e JOIN category c ON c.id = e.category_id
                            WHERE e.account_id = a.id AND e.entry_date <= %1$s), 0)
                + COALESCE((SELECT SUM(t.amount) FROM transfer t
                            WHERE t.to_account_id = a.id AND t.transfer_date <= %1$s), 0)
                - COALESCE((SELECT SUM(t.amount) FROM transfer t
                            WHERE t.from_account_id = a.id AND t.transfer_date <= %1$s), 0)
                """.formatted(date);
    }

    static final String ENTRY_RANGE = """
            <if test="from != null"> AND e.entry_date &gt;= #{from}</if>
            <if test="to != null"> AND e.entry_date &lt;= #{to}</if>
            """;

    static final String TRANSFER_RANGE = """
            <if test="from != null"> AND t.transfer_date &gt;= #{from}</if>
            <if test="to != null"> AND t.transfer_date &lt;= #{to}</if>
            """;

    /** Movimenti per account (entry e trasferimenti nelle due direzioni); il periodo finisce nella colonna p. */
    static String movements(String entryPeriod, String transferPeriod) {
        return """
                SELECT %1$s AS p, e.account_id AS acc,
                       CASE WHEN c.type = 'INCOME' THEN e.amount ELSE 0 END AS income,
                       CASE WHEN c.type = 'EXPENSE' THEN e.amount ELSE 0 END AS expense,
                       0 AS tin, 0 AS tout
                FROM entry e JOIN category c ON c.id = e.category_id
                WHERE e.board_id = #{boardId} %3$s
                UNION ALL
                SELECT %2$s, t.from_account_id, 0, 0, 0, t.amount FROM transfer t
                WHERE t.board_id = #{boardId} %4$s
                UNION ALL
                SELECT %2$s, t.to_account_id, 0, 0, t.amount, 0 FROM transfer t
                WHERE t.board_id = #{boardId} %4$s
                """.formatted(entryPeriod, transferPeriod, ENTRY_RANGE, TRANSFER_RANGE);
    }

    static final String ACCOUNT_TOTALS = """
            SUM(income) AS income, SUM(expense) AS expense, SUM(tin) AS transfers_in, SUM(tout) AS transfers_out,
            SUM(expense) + SUM(tout) - SUM(tin) AS net_expense""";

    static final String PERIODS = """
            generate_series(date_trunc(#{unit}, #{from}::date), date_trunc(#{unit}, #{to}::date),
                            ('1 ' || #{unit})::interval)""";

    public static String balances() {
        return "SELECT #{date}::date AS date, a.id AS account_id, " + balance("#{date}::date")
                + " AS balance FROM account a WHERE a.board_id = #{boardId} ORDER BY a.id";
    }

    public static String totalsByCategory() {
        return "<script>SELECT c.id AS category_id, c.type AS category_type, SUM(e.amount) AS total "
                + "FROM entry e JOIN category c ON c.id = e.category_id WHERE e.board_id = #{boardId}" + ENTRY_RANGE
                + " GROUP BY c.id, c.type ORDER BY c.type, c.id</script>";
    }

    public static String totalsByAccount() {
        return "<script>SELECT acc AS account_id, " + ACCOUNT_TOTALS + " FROM (" + movements("NULL", "NULL")
                + ") m GROUP BY acc ORDER BY acc</script>";
    }

    public static String trend() {
        return """
                <script>
                WITH periods AS (SELECT %s::date AS p)
                SELECT periods.p AS period_start,
                       COALESCE(SUM(CASE WHEN c.type = 'INCOME' THEN e.amount END), 0) AS income,
                       COALESCE(SUM(CASE WHEN c.type = 'EXPENSE' THEN e.amount END), 0) AS expense
                FROM periods
                LEFT JOIN entry e ON e.board_id = #{boardId} AND date_trunc(#{unit}, e.entry_date)::date = periods.p
                     AND e.entry_date &gt;= #{from} AND e.entry_date &lt;= #{to}
                LEFT JOIN category c ON c.id = e.category_id
                GROUP BY periods.p ORDER BY periods.p
                </script>""".formatted(PERIODS);
    }

    public static String trendByCategory() {
        return """
                <script>
                SELECT date_trunc(#{unit}, e.entry_date)::date AS period_start, c.id AS category_id,
                       c.type AS category_type,
                       CASE WHEN c.type = 'INCOME' THEN SUM(e.amount) ELSE 0 END AS income,
                       CASE WHEN c.type = 'EXPENSE' THEN SUM(e.amount) ELSE 0 END AS expense
                FROM entry e JOIN category c ON c.id = e.category_id
                WHERE e.board_id = #{boardId} AND e.entry_date &gt;= #{from} AND e.entry_date &lt;= #{to}
                GROUP BY 1, c.id, c.type ORDER BY 1, c.type, c.id
                </script>""";
    }

    public static String trendByAccount() {
        return "<script>SELECT p AS period_start, acc AS account_id, " + ACCOUNT_TOTALS + " FROM ("
                + movements("date_trunc(#{unit}, e.entry_date)::date", "date_trunc(#{unit}, t.transfer_date)::date")
                + ") m GROUP BY p, acc ORDER BY p, acc</script>";
    }

    public static String balanceTrend() {
        return """
                WITH periods AS (
                  SELECT LEAST((p + ('1 ' || #{unit})::interval - interval '1 day')::date, #{to}::date) AS d
                  FROM %s AS p)
                SELECT periods.d AS date, a.id AS account_id, %s AS balance
                FROM periods CROSS JOIN account a
                WHERE a.board_id = #{boardId}
                ORDER BY periods.d, a.id""".formatted(PERIODS, balance("periods.d"));
    }
}
