package org.eclipse.tradista.core.message.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.error.model.Error.Status;
import org.eclipse.tradista.core.message.model.ImportError;
import org.eclipse.tradista.core.message.model.ImportError.ImportErrorType;
import org.eclipse.tradista.core.message.model.IncomingMessage;
import org.eclipse.tradista.core.workflow.persistence.StatusSQL;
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

class ImportErrorSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension
			.withScripts("ERROR.sql", "WORKFLOW.sql", "STATUS.sql", "MESSAGE.sql", "IMPORT_ERROR.sql")
			.withStatements("INSERT INTO WORKFLOW (ID, DESCRIPTION, NAME) VALUES (1, 'Msg WF', 'MsgWorkflow')",
					"INSERT INTO STATUS (ID, WORKFLOW_ID, DTYPE, NAME) VALUES (1, 1, 'Status', 'NEW')")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@BeforeEach
	void cleanTables() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM IMPORT_ERROR", "DELETE FROM ERROR",
				"DELETE FROM MESSAGE");
	}

	@Test
	void testSaveAndGetImportError() {
		IncomingMessage msg = createIncomingMessage();
		ImportError error = createImportError(msg);

		long errorId = ImportErrorSQL.saveImportError(error);
		assertTrue(errorId > 0);

		ImportError fetched = ImportErrorSQL.getImportError(msg.getId(), ImportErrorType.MAPPING);
		assertNotNull(fetched);
		assertEquals("Mapping failed", fetched.getErrorMessage());
		assertEquals(Status.UNSOLVED, fetched.getStatus());
	}

	@Test
	void testGetImportErrorsWithFilters() {
		IncomingMessage msg = createIncomingMessage();
		ImportErrorSQL.saveImportError(createImportError(msg));

		List<ImportError> list = ImportErrorSQL.getImportErrors(Set.of("SWIFT"), Set.of("SWIFT_IN"), msg.getId(),
				Status.UNSOLVED, ImportErrorType.MAPPING, null, null, null, null);
		assertNotNull(list);
		assertEquals(1, list.size());
	}

	@Test
	void testUpdateImportError() {
		IncomingMessage msg = createIncomingMessage();
		ImportError error = createImportError(msg);
		ImportErrorSQL.saveImportError(error);

		error.setStatus(Status.SOLVED);
		error.setSolvingDate(LocalDateTime.now());
		ImportErrorSQL.saveImportError(error);
		assertEquals(Status.SOLVED, ImportErrorSQL.getImportError(msg.getId(), ImportErrorType.MAPPING).getStatus());
	}

	private IncomingMessage createIncomingMessage() {
		Instant now = Instant.now();
		IncomingMessage msg = IncomingMessage.builder().type("SWIFT").interfaceName("SWIFT_IN").content("<xml/>")
				.status(StatusSQL.getStatusById(1L)).creationTime(now).lastUpdateTime(now).build();
		MessageSQL.saveMessage(msg);
		return msg;
	}

	private ImportError createImportError(IncomingMessage msg) {
		ImportError error = new ImportError();
		error.setMessage(msg);
		error.setImportErrorType(ImportErrorType.MAPPING);
		error.setErrorMessage("Mapping failed");
		error.setStatus(Status.UNSOLVED);
		error.setErrorDate(LocalDateTime.now());
		return error;
	}

}