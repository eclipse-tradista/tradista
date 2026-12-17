package org.eclipse.tradista.ai.agent.persistence;

import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.ID;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.NAME;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;

import org.eclipse.tradista.ai.agent.model.Agent;
import org.eclipse.tradista.core.common.exception.TradistaTechnicalException;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.util.Field;
import org.eclipse.tradista.core.common.persistence.util.Table;
import org.eclipse.tradista.core.common.persistence.util.TradistaDBUtil;

/********************************************************************************
 * Copyright (c) 2017 Olivier Asuncion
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

public class AgentSQL {

	public static final Field ID_FIELD = new Field(ID);

	public static final Field NAME_FIELD = new Field(NAME);

	public static final Field ONLY_INFORMATIVE_FIELD = new Field("ONLY_INFORMATIVE");

	public static final Field STARTED_FIELD = new Field("STARTED");

	private static final Field[] FIELDS = { ID_FIELD, NAME_FIELD, ONLY_INFORMATIVE_FIELD, STARTED_FIELD };

	public static final Table AGENT_TABLE = new Table("AGENT", FIELDS);

	public static long saveAgent(Agent agent) {
		long agentId = 0;

		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtSaveAgent = (agent.getId() != 0)
						? TradistaDBUtil.buildUpdatePreparedStatement(con, ID_FIELD, AGENT_TABLE, NAME_FIELD,
								ONLY_INFORMATIVE_FIELD, STARTED_FIELD)
						: TradistaDBUtil.buildInsertPreparedStatement(con, AGENT_TABLE, NAME_FIELD,
								ONLY_INFORMATIVE_FIELD, STARTED_FIELD)) {
			if (agent.getId() != 0) {
				stmtSaveAgent.setLong(4, agent.getId());
			}
			stmtSaveAgent.setString(1, agent.getName());
			stmtSaveAgent.setBoolean(2, agent.isOnlyInformative());
			stmtSaveAgent.setBoolean(3, agent.isStarted());
			stmtSaveAgent.executeUpdate();

			if (agent.getId() == 0) {
				try (ResultSet generatedKeys = stmtSaveAgent.getGeneratedKeys()) {
					if (generatedKeys.next()) {
						agentId = generatedKeys.getLong(1);
					} else {
						throw new SQLException("Creating agent failed, no generated key obtained.");
					}
				}
			} else {
				agentId = agent.getId();
			}

		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		agent.setId(agentId);
		return agentId;
	}

	public static Agent getAgentById(long id) {
		Agent agent = null;
		StringBuilder sqlQuery = new StringBuilder(TradistaDBUtil.buildSelectQuery(AGENT_TABLE));
		TradistaDBUtil.addParameterizedFilter(sqlQuery, ID_FIELD);

		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetAgentById = con.prepareStatement(sqlQuery.toString())) {
			stmtGetAgentById.setLong(1, id);
			try (ResultSet results = stmtGetAgentById.executeQuery()) {
				while (results.next()) {
					agent = buildAgent(results);
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return agent;
	}

	public static Agent getAgentByName(String name) {
		Agent agent = null;
		StringBuilder sqlQuery = new StringBuilder(TradistaDBUtil.buildSelectQuery(AGENT_TABLE));
		TradistaDBUtil.addParameterizedFilter(sqlQuery, NAME_FIELD);

		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetAgentByName = con.prepareStatement(sqlQuery.toString())) {
			stmtGetAgentByName.setString(1, name);
			try (ResultSet results = stmtGetAgentByName.executeQuery()) {
				while (results.next()) {
					agent = buildAgent(results);
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return agent;
	}

	public static Set<Agent> getAllStartedAgents() {
		Set<Agent> agents = null;
		StringBuilder sqlQuery = new StringBuilder(TradistaDBUtil.buildSelectQuery(AGENT_TABLE));
		TradistaDBUtil.addFilter(sqlQuery, STARTED_FIELD, true);
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetAllStartedAgents = con.prepareStatement(sqlQuery.toString());
				ResultSet results = stmtGetAllStartedAgents.executeQuery()) {
			while (results.next()) {
				if (agents == null) {
					agents = new HashSet<>();
				}
				agents.add(buildAgent(results));
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return agents;
	}

	private static Agent buildAgent(ResultSet results) throws SQLException {
		Agent agent = new Agent(results.getString(NAME_FIELD.getName()));
		agent.setId(results.getLong(ID_FIELD.getName()));
		agent.setOnlyInformative(results.getBoolean(ONLY_INFORMATIVE_FIELD.getName()));
		agent.setStarted(results.getBoolean(STARTED_FIELD.getName()));
		return agent;
	}

}