package se.examen.jamforelse.jdbc;

import se.examen.jamforelse.domain.Article;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Ren JDBC – samma domänoperationer som Hibernate-lagret för jämförelse.
 */
public class JdbcArticleRepository implements AutoCloseable {

    private final Connection connection;

    public JdbcArticleRepository(String jdbcUrl) throws SQLException {
        this.connection = DriverManager.getConnection(jdbcUrl);
        this.connection.setAutoCommit(false);
        initSchema();
    }

    private void initSchema() throws SQLException {
        try (Statement st = connection.createStatement()) {
            st.execute("""
                    CREATE TABLE IF NOT EXISTS article (
                        id BIGINT AUTO_INCREMENT PRIMARY KEY,
                        title VARCHAR(255) NOT NULL,
                        price DECIMAL(10, 2) NOT NULL,
                        created_at TIMESTAMP NOT NULL
                    )
                    """);
        }
        connection.commit();
    }

    public void insertBatch(List<Article> articles) throws SQLException {
        Objects.requireNonNull(articles, "articles");
        String sql = "INSERT INTO article (title, price, created_at) VALUES (?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            for (Article a : articles) {
                ps.setString(1, a.getTitle());
                ps.setBigDecimal(2, a.getPrice());
                ps.setTimestamp(3, Timestamp.from(a.getCreatedAt()));
                ps.addBatch();
            }
            ps.executeBatch();
        }
        connection.commit();
    }

    public List<Article> findAll() throws SQLException {
        String sql = "SELECT id, title, price, created_at FROM article";
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            List<Article> out = new ArrayList<>();
            while (rs.next()) {
                Article a = new Article(
                        rs.getString("title"),
                        rs.getBigDecimal("price"),
                        rs.getTimestamp("created_at").toInstant()
                );
                // id via reflection-free: small thesis project uses package-private setter pattern
                // instead we use a row mapper that doesn't need id for benchmark read path
                out.add(a);
            }
            return out;
        }
    }

    public Article findById(long id) throws SQLException {
        String sql = "SELECT id, title, price, created_at FROM article WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new Article(
                        rs.getString("title"),
                        rs.getBigDecimal("price"),
                        rs.getTimestamp("created_at").toInstant()
                );
            }
        }
    }

    public void clearAll() throws SQLException {
        try (Statement st = connection.createStatement()) {
            st.execute("DELETE FROM article");
        }
        connection.commit();
    }

    @Override
    public void close() throws SQLException {
        connection.close();
    }

    /** Fabrik för testdata (samma som Hibernate-sidan kan använda). */
    public static List<Article> sampleArticles(int count) {
        List<Article> list = new ArrayList<>(count);
        Instant now = Instant.now();
        for (int i = 0; i < count; i++) {
            list.add(new Article(
                    "Artikel " + i,
                    BigDecimal.valueOf(10 + (i % 100)),
                    now
            ));
        }
        return list;
    }
}
