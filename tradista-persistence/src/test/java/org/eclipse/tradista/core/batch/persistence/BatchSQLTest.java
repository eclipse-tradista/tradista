package org.eclipse.tradista.core.batch.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

import org.eclipse.tradista.core.batch.model.TradistaJobExecution;
import org.eclipse.tradista.core.batch.service.BatchBusinessDelegate;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.mockito.MockedConstruction;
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

class BatchSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("JOB_EXECUTION.sql").onSetup(ds -> {
		MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
		mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
		mocked.when(TradistaDB::getDataSource).thenReturn(ds);
		MockedConstruction<BatchBusinessDelegate> mockedDelegate = mockConstruction(BatchBusinessDelegate.class,
				(mock, context) -> when(mock.getJobInstanceByNameAndPo(anyString(), anyString())).thenReturn(null));
		return () -> {
			mockedDelegate.close();
			mocked.close();
		};
	});

	@BeforeEach
	void clearData() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM JOB_EXECUTION");
	}

	@Test
	void testSaveAndGetJobExecutionById() {
		LocalDateTime start = LocalDateTime.of(2026, 6, 15, 10, 0, 0);
		long id = BatchSQL.saveJobExecution("trig-1", "PO1", "IN PROGRESS", start, null, null, "ImportQuotesJob",
				"ImportQuotes");
		assertTrue(id > 0);

		TradistaJobExecution loaded = BatchSQL.getJobExecutionById("trig-1");
		assertNotNull(loaded);
		assertEquals("IN PROGRESS", loaded.getStatus());
		assertEquals("ImportQuotes", loaded.getJobType());
	}

	@Test
	void testUpdateJobExecutionStatus() {
		LocalDateTime start = LocalDateTime.of(2026, 6, 15, 10, 0, 0);
		BatchSQL.saveJobExecution("trig-2", "PO1", "IN PROGRESS", start, null, null, "ImportQuotesJob", "ImportQuotes");

		LocalDateTime end = LocalDateTime.of(2026, 6, 15, 10, 5, 0);
		BatchSQL.saveJobExecution("trig-2", "PO1", "FAILED", start, end, "Timeout", "ImportQuotesJob", "ImportQuotes");

		TradistaJobExecution updated = BatchSQL.getJobExecutionById("trig-2");
		assertNotNull(updated);
		assertEquals("FAILED", updated.getStatus());
		assertEquals("Timeout", updated.getErrorCause());
		assertNotNull(updated.getEndTime());
	}

	@Test
	void testGetJobExecutionsByDateAndPo() {
		LocalDateTime start = LocalDateTime.of(2026, 6, 15, 10, 0, 0);
		BatchSQL.saveJobExecution("trig-3", "PO1", "IN PROGRESS", start, null, null, "ImportQuotesJob", "ImportQuotes");

		Set<TradistaJobExecution> executions = BatchSQL.getJobExecutions(LocalDate.of(2026, 6, 15), "PO1");
		assertNotNull(executions);
		assertEquals(1, executions.size());
	}

}