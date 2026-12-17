package org.eclipse.tradista.core.workflow.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mockStatic;

import java.sql.Connection;
import java.sql.Statement;

import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.workflow.model.Status;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.mockito.MockedStatic;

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

class StatusSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("WORKFLOW.sql", "STATUS.sql").onSetup(ds -> {
		MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
		mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
		mocked.when(TradistaDB::getDataSource).thenReturn(ds);
		return mocked;
	});

	@BeforeEach
	void cleanTables() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM STATUS", "DELETE FROM WORKFLOW");
	}

	@Test
	void testGetStatusByIdFound() throws Exception {
		try (Connection con = TradistaDB.getConnection(); Statement stmt = con.createStatement()) {
			stmt.executeUpdate("INSERT INTO WORKFLOW (ID, DESCRIPTION, NAME) VALUES (1, 'Trade WF', 'TradeWorkflow')");
			stmt.executeUpdate("INSERT INTO STATUS (ID, WORKFLOW_ID, DTYPE, NAME) VALUES (10, 1, 'Status', 'NEW')");
		}

		Status status = StatusSQL.getStatusById(10L);
		assertNotNull(status);
		assertEquals(10L, status.getId());
		assertEquals("NEW", status.getName());
		assertEquals("TradeWorkflow", status.getWorkflowName());
	}

	@Test
	void testGetStatusByIdNotFound() {
		assertNull(StatusSQL.getStatusById(999L));
	}

}