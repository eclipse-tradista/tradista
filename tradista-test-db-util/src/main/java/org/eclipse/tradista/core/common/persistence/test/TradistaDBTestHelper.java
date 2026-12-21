package org.eclipse.tradista.core.common.persistence.test;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.sql.Statement;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

import javax.sql.DataSource;

/********************************************************************************
 * Copyright (c) 2026 Olivier Asuncion
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Apache License, Version 2.0 which is available at
 * https://www.apache.org/licenses/LICENSE-2.0.
 * 
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations under
 * the License.
 * 
 * SPDX-License-Identifier: Apache-2.0
 ********************************************************************************/

public final class TradistaDBTestHelper {

	public static final String DB_TYPE_PROPERTY = "tradista.db.type";
	private static final String DEFAULT_DB_TYPE = "derby";

	private TradistaDBTestHelper() {
	}

	public static DataSource createInMemoryDataSource(String dbName) {
		String dbType = System.getProperty(DB_TYPE_PROPERTY, DEFAULT_DB_TYPE);
		return createInMemoryDataSource(dbType, dbName);
	}

	public static DataSource createInMemoryDataSource(String dbType, String dbName) {
		return createDataSource(buildInMemoryJdbcUrl(dbType, dbName));
	}

	private static String buildInMemoryJdbcUrl(String dbType, String dbName) {
		String normalizedType = (dbType == null) ? DEFAULT_DB_TYPE : dbType.toLowerCase(Locale.ROOT);
		return switch (normalizedType) {
		case "derby" -> "jdbc:derby:memory:" + dbName + ";create=true";
		default -> throw new IllegalArgumentException("Unsupported database type: " + dbType);
		};
	}

	public static DataSource createDataSource(String jdbcUrl) {
		return new DataSource() {
			private PrintWriter logWriter;
			private int loginTimeout;

			@Override
			public Connection getConnection() throws SQLException {
				return DriverManager.getConnection(jdbcUrl);
			}

			@Override
			public Connection getConnection(String username, String password) throws SQLException {
				return DriverManager.getConnection(jdbcUrl, username, password);
			}

			@Override
			public PrintWriter getLogWriter() {
				return logWriter;
			}

			@Override
			public void setLogWriter(PrintWriter out) {
				this.logWriter = out;
			}

			@Override
			public void setLoginTimeout(int seconds) {
				this.loginTimeout = seconds;
			}

			@Override
			public int getLoginTimeout() {
				return loginTimeout;
			}

			@Override
			public Logger getParentLogger() throws SQLFeatureNotSupportedException {
				throw new SQLFeatureNotSupportedException();
			}

			@Override
			public <T> T unwrap(Class<T> iface) throws SQLException {
				if (iface.isInstance(this)) {
					return iface.cast(this);
				}
				throw new SQLException("Not a wrapper for " + iface);
			}

			@Override
			public boolean isWrapperFor(Class<?> iface) {
				return iface.isInstance(this);
			}
		};
	}

	public static void executeSqlScript(DataSource ds, Path sqlFile) throws SQLException, IOException {
		String content = Files.readString(sqlFile);
		try (Connection con = ds.getConnection(); Statement stmt = con.createStatement()) {
			for (String raw : content.split(";")) {
				String sql = raw.trim();
				if (!sql.isEmpty()) {
					stmt.execute(sql);
				}
			}
		}
	}

	public static void executeStatements(DataSource ds, String... statements) throws SQLException {
		try (Connection con = ds.getConnection(); Statement stmt = con.createStatement()) {
			for (String sql : statements) {
				stmt.execute(sql);
			}
		}
	}

	public static void deleteTables(DataSource ds, String... tables) throws SQLException {
		try (Connection con = ds.getConnection(); Statement stmt = con.createStatement()) {
			for (String table : tables) {
				stmt.execute("DELETE FROM " + table);
			}
		}
	}

	public static void deleteAllTables(DataSource ds, String... excludedTables) throws SQLException {
		Set<String> excluded = new HashSet<>();
		if (excludedTables != null) {
			for (String table : excludedTables) {
				if (table != null) {
					excluded.add(table.toUpperCase(Locale.ROOT));
				}
			}
		}

		try (Connection con = ds.getConnection()) {
			DatabaseMetaData metaData = con.getMetaData();
			Map<String, String> tableSchemas = new LinkedHashMap<>();
			try (ResultSet rs = metaData.getTables(null, null, null, new String[] { "TABLE" })) {
				while (rs.next()) {
					String schema = rs.getString("TABLE_SCHEM");
					String tableName = rs.getString("TABLE_NAME");
					if (tableName != null && !excluded.contains(tableName.toUpperCase(Locale.ROOT))) {
						tableSchemas.put(tableName.toUpperCase(Locale.ROOT), schema);
					}
				}
			}

			if (tableSchemas.isEmpty()) {
				return;
			}

			// child -> parents (child must be deleted before parent)
			Map<String, Set<String>> parentsByChild = new HashMap<>();
			Map<String, Set<String>> childrenByParent = new HashMap<>();
			Map<String, Integer> inDegree = new HashMap<>();
			for (String table : tableSchemas.keySet()) {
				parentsByChild.put(table, new HashSet<>());
				childrenByParent.put(table, new HashSet<>());
				inDegree.put(table, 0);
			}

			for (Map.Entry<String, String> entry : tableSchemas.entrySet()) {
				String child = entry.getKey();
				String schema = entry.getValue();
				try (ResultSet rs = metaData.getImportedKeys(null, schema, child)) {
					while (rs.next()) {
						String parent = rs.getString("PKTABLE_NAME");
						if (parent != null) {
							String parentUpper = parent.toUpperCase(Locale.ROOT);
							if (!parentUpper.equals(child) && tableSchemas.containsKey(parentUpper)
									&& parentsByChild.get(child).add(parentUpper)) {
								childrenByParent.get(parentUpper).add(child);
							}
						}
					}
				}
			}

			// Topological sort: delete children (tables with 0 remaining children) first
			for (String table : tableSchemas.keySet()) {
				inDegree.put(table, childrenByParent.get(table).size());
			}

			Deque<String> queue = new ArrayDeque<>();
			for (Map.Entry<String, Integer> entry : inDegree.entrySet()) {
				if (entry.getValue() == 0) {
					queue.add(entry.getKey());
				}
			}

			List<String> deletionOrder = new ArrayList<>(tableSchemas.size());
			while (!queue.isEmpty()) {
				String table = queue.poll();
				deletionOrder.add(table);
				for (String parent : parentsByChild.get(table)) {
					int remaining = inDegree.get(parent) - 1;
					inDegree.put(parent, remaining);
					if (remaining == 0) {
						queue.add(parent);
					}
				}
			}

			// Append any remaining tables in case of cyclic references
			if (deletionOrder.size() < tableSchemas.size()) {
				for (String table : tableSchemas.keySet()) {
					if (!deletionOrder.contains(table)) {
						deletionOrder.add(table);
					}
				}
			}

			String quote = metaData.getIdentifierQuoteString();
			try (Statement stmt = con.createStatement()) {
				for (String table : deletionOrder) {
					stmt.execute("DELETE FROM " + quote + table + quote);
				}
			}
		}
	}

}