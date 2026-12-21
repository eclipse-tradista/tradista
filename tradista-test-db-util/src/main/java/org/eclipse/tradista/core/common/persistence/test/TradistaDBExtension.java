package org.eclipse.tradista.core.common.persistence.test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

import javax.sql.DataSource;

import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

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

public class TradistaDBExtension implements BeforeAllCallback, BeforeEachCallback, AfterAllCallback {

	private static final Path DEFAULT_SQL_DIR = Path.of("..", "tradista-db-setup", "sql");

	private String dbName;
	private Path sqlDir = DEFAULT_SQL_DIR;
	private final List<Path> scriptPaths = new ArrayList<>();
	private final List<String> statements = new ArrayList<>();
	private boolean cleanBeforeEach;
	private final Set<String> excludedTables = new LinkedHashSet<>();
	private Function<DataSource, AutoCloseable> setupHook;
	private DataSource dataSource;
	private AutoCloseable closeable;

	private TradistaDBExtension(String dbName) {
		this.dbName = dbName;
	}

	public static TradistaDBExtension create() {
		return new TradistaDBExtension(null);
	}

	public static TradistaDBExtension forDb(String dbName) {
		return new TradistaDBExtension(dbName);
	}

	public static TradistaDBExtension withScripts(String... scripts) {
		return create().addScripts(scripts);
	}

	public TradistaDBExtension withSqlDir(Path sqlDir) {
		this.sqlDir = sqlDir;
		return this;
	}

	public TradistaDBExtension addScripts(String... scripts) {
		for (String script : scripts) {
			this.scriptPaths.add(sqlDir.resolve(script));
		}
		return this;
	}

	public TradistaDBExtension addScriptPaths(Path... paths) {
		this.scriptPaths.addAll(Arrays.asList(paths));
		return this;
	}

	public TradistaDBExtension withStatements(String... statements) {
		this.statements.addAll(Arrays.asList(statements));
		return this;
	}

	public TradistaDBExtension onSetup(Function<DataSource, AutoCloseable> setupHook) {
		this.setupHook = setupHook;
		return this;
	}

	public TradistaDBExtension cleanBeforeEach() {
		this.cleanBeforeEach = true;
		return this;
	}

	public TradistaDBExtension cleanBeforeEachExcept(String... excludedTables) {
		this.cleanBeforeEach = true;
		if (excludedTables != null) {
			this.excludedTables.addAll(Arrays.asList(excludedTables));
		}
		return this;
	}

	public DataSource getDataSource() {
		return dataSource;
	}

	@Override
	public void beforeAll(ExtensionContext context) throws Exception {
		String effectiveDbName = (dbName != null && !dbName.isBlank()) ? dbName
				: context.getRequiredTestClass().getSimpleName() + "_" + UUID.randomUUID().toString().replace("-", "");
		this.dataSource = TradistaDBTestHelper.createInMemoryDataSource(effectiveDbName);
		for (Path scriptPath : scriptPaths) {
			TradistaDBTestHelper.executeSqlScript(dataSource, scriptPath);
		}
		if (!statements.isEmpty()) {
			TradistaDBTestHelper.executeStatements(dataSource, statements.toArray(String[]::new));
		}
		if (setupHook != null) {
			this.closeable = setupHook.apply(dataSource);
		}
	}

	@Override
	public void beforeEach(ExtensionContext context) throws Exception {
		if (cleanBeforeEach) {
			TradistaDBTestHelper.deleteAllTables(dataSource, excludedTables.toArray(String[]::new));
		}
	}

	@Override
	public void afterAll(ExtensionContext context) throws Exception {
		if (closeable != null) {
			closeable.close();
		}
	}

}