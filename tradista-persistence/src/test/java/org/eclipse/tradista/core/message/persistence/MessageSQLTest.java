package org.eclipse.tradista.core.message.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.message.model.IncomingMessage;
import org.eclipse.tradista.core.message.model.Message;
import org.eclipse.tradista.core.message.model.OutgoingMessage;
import org.eclipse.tradista.core.workflow.model.Status;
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

class MessageSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("WORKFLOW.sql", "STATUS.sql", "MESSAGE.sql")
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
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM MESSAGE");
	}

	@Test
	void testSaveAndGetMessageById() {
		Status status = StatusSQL.getStatusById(1L);
		Instant now = Instant.now();

		IncomingMessage inMsg = IncomingMessage.builder().type("SWIFT").interfaceName("SWIFT_IN").objectId(100L)
				.objectType("Trade").content("<msg>in</msg>").status(status).creationTime(now).lastUpdateTime(now)
				.build();
		long inId = MessageSQL.saveMessage(inMsg);
		assertTrue(inId > 0);

		Message fetched = MessageSQL.getMessageById(inId);
		assertNotNull(fetched);
		assertEquals("SWIFT", fetched.getType());
		assertEquals("<msg>in</msg>", fetched.getContent());
	}

	@Test
	void testUpdateMessage() {
		Status status = StatusSQL.getStatusById(1L);
		Instant now = Instant.now();

		IncomingMessage inMsg = IncomingMessage.builder().type("SWIFT").interfaceName("SWIFT_IN").objectId(100L)
				.objectType("Trade").content("<msg>in</msg>").status(status).creationTime(now).lastUpdateTime(now)
				.build();
		long inId = MessageSQL.saveMessage(inMsg);

		IncomingMessage updated = IncomingMessage.builder().id(inId).type("SWIFT").interfaceName("SWIFT_IN")
				.objectId(100L).objectType("Trade").content("<msg>updated</msg>").status(status).creationTime(now)
				.lastUpdateTime(now).build();
		MessageSQL.saveMessage(updated);
		assertEquals("<msg>updated</msg>", MessageSQL.getMessageById(inId).getContent());
	}

	@Test
	void testGetMessagesWithFilters() {
		Status status = StatusSQL.getStatusById(1L);
		Instant now = Instant.now();

		IncomingMessage inMsg = IncomingMessage.builder().type("SWIFT").interfaceName("SWIFT_IN").objectId(100L)
				.objectType("Trade").content("<msg>in</msg>").status(status).creationTime(now).lastUpdateTime(now)
				.build();
		long inId = MessageSQL.saveMessage(inMsg);

		OutgoingMessage outMsg = OutgoingMessage.builder().type("FIX").interfaceName("FIX_OUT").objectId(200L)
				.objectType("Transfer").content("<msg>out</msg>").status(status).creationTime(now).lastUpdateTime(now)
				.build();
		MessageSQL.saveMessage(outMsg);

		List<Message> incomingOnly = MessageSQL.getMessages(0, Boolean.TRUE, Set.of("SWIFT"), Set.of("SWIFT_IN"), 100L,
				Set.of("Trade"), Set.of("NEW"), null, null, null, null);
		assertNotNull(incomingOnly);
		assertEquals(1, incomingOnly.size());
		assertEquals(inId, incomingOnly.get(0).getId());
	}

}