package org.eclipse.tradista.core.common.persistence.test;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.sql.Statement;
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

	private TradistaDBTestHelper() {
	}

	public static DataSource createInMemoryDataSource(String dbName) {
		String jdbcUrl = "jdbc:derby:memory:" + dbName + ";create=true";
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

}