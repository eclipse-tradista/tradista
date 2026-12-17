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
import org.eclipse.tradista.core.message.model.ExportError;
import org.eclipse.tradista.core.message.model.ExportError.ExportErrorType;
import org.eclipse.tradista.core.message.model.OutgoingMessage;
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

class ExportErrorSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension
			.withScripts("ERROR.sql", "WORKFLOW.sql", "STATUS.sql", "MESSAGE.sql", "EXPORT_ERROR.sql")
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
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM EXPORT_ERROR", "DELETE FROM ERROR",
				"DELETE FROM MESSAGE");
	}

	@Test
	void testSaveAndGetExportError() {
		OutgoingMessage msg = createOutgoingMessage();
		ExportError error = createExportError(msg);

		long errorId = ExportErrorSQL.saveExportError(error);
		assertTrue(errorId > 0);

		ExportError fetched = ExportErrorSQL.getExportError(msg.getId(), ExportErrorType.GENERATION);
		assertNotNull(fetched);
		assertEquals("Generation failed", fetched.getErrorMessage());
		assertEquals(Status.UNSOLVED, fetched.getStatus());
	}

	@Test
	void testGetExportErrorsWithFilters() {
		OutgoingMessage msg = createOutgoingMessage();
		ExportErrorSQL.saveExportError(createExportError(msg));

		List<ExportError> list = ExportErrorSQL.getExportErrors(Set.of("SWIFT"), Set.of("SWIFT_OUT"), msg.getId(),
				Status.UNSOLVED, ExportErrorType.GENERATION, null, null, null, null);
		assertNotNull(list);
		assertEquals(1, list.size());
	}

	@Test
	void testUpdateExportError() {
		OutgoingMessage msg = createOutgoingMessage();
		ExportError error = createExportError(msg);
		ExportErrorSQL.saveExportError(error);

		error.setStatus(Status.SOLVED);
		error.setSolvingDate(LocalDateTime.now());
		ExportErrorSQL.saveExportError(error);
		assertEquals(Status.SOLVED, ExportErrorSQL.getExportError(msg.getId(), ExportErrorType.GENERATION).getStatus());
	}

	private OutgoingMessage createOutgoingMessage() {
		Instant now = Instant.now();
		OutgoingMessage msg = OutgoingMessage.builder().type("SWIFT").interfaceName("SWIFT_OUT").content("<xml/>")
				.status(StatusSQL.getStatusById(1L)).creationTime(now).lastUpdateTime(now).build();
		MessageSQL.saveMessage(msg);
		return msg;
	}

	private ExportError createExportError(OutgoingMessage msg) {
		ExportError error = new ExportError();
		error.setMessage(msg);
		error.setExportErrorType(ExportErrorType.GENERATION);
		error.setErrorMessage("Generation failed");
		error.setStatus(Status.UNSOLVED);
		error.setErrorDate(LocalDateTime.now());
		return error;
	}

}