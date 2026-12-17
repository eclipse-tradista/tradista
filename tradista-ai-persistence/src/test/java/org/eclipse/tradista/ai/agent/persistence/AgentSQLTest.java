package org.eclipse.tradista.ai.agent.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.nio.file.Path;
import java.util.Set;

import org.eclipse.tradista.ai.agent.model.Agent;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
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

class AgentSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.create()
			.withSqlDir(Path.of("..", "tradista-ai-db-setup", "sql")).addScripts("AGENT.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@BeforeEach
	void cleanTable() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM AGENT");
	}

	@Test
	void testSaveAndGetAgentById() {
		Agent agent = new Agent("AgentOne");
		agent.setOnlyInformative(true);
		agent.setStarted(true);

		long id = AgentSQL.saveAgent(agent);
		assertTrue(id > 0);
		assertEquals(id, agent.getId());

		Agent byId = AgentSQL.getAgentById(id);
		assertNotNull(byId);
		assertEquals("AgentOne", byId.getName());
		assertTrue(byId.isOnlyInformative());
		assertTrue(byId.isStarted());
	}

	@Test
	void testGetAgentByName() {
		Agent agent = new Agent("AgentTwo");
		agent.setOnlyInformative(false);
		agent.setStarted(false);
		long id = AgentSQL.saveAgent(agent);

		Agent byName = AgentSQL.getAgentByName("AgentTwo");
		assertNotNull(byName);
		assertEquals(id, byName.getId());
		assertFalse(byName.isOnlyInformative());
		assertFalse(byName.isStarted());

		assertNull(AgentSQL.getAgentByName("NonExistent"));
	}

	@Test
	void testGetAllStartedAgents() {
		Agent startedAgent = new Agent("StartedAgent");
		startedAgent.setStarted(true);
		AgentSQL.saveAgent(startedAgent);

		Agent stoppedAgent = new Agent("StoppedAgent");
		stoppedAgent.setStarted(false);
		AgentSQL.saveAgent(stoppedAgent);

		Set<Agent> started = AgentSQL.getAllStartedAgents();
		assertNotNull(started);
		assertEquals(1, started.size());
		assertEquals("StartedAgent", started.iterator().next().getName());
	}

	@Test
	void testUpdateAgent() {
		Agent agent = new Agent("AgentOne");
		agent.setOnlyInformative(true);
		agent.setStarted(true);
		long id = AgentSQL.saveAgent(agent);

		Agent toUpdate = new Agent("AgentOneUpdated");
		toUpdate.setId(id);
		toUpdate.setOnlyInformative(true);
		toUpdate.setStarted(false);
		AgentSQL.saveAgent(toUpdate);

		Agent updated = AgentSQL.getAgentById(id);
		assertEquals("AgentOneUpdated", updated.getName());
		assertFalse(updated.isStarted());
		assertNull(AgentSQL.getAllStartedAgents());
	}

}