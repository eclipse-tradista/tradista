package org.eclipse.tradista.core.daycountconvention.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mockStatic;

import java.util.Set;

import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.daycountconvention.model.DayCountConvention;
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

class DayCountConventionSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("DAY_COUNT_CONVENTION.sql").onSetup(ds -> {
		MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
		mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
		mocked.when(TradistaDB::getDataSource).thenReturn(ds);
		return mocked;
	});

	@BeforeEach
	void cleanTable() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM DAY_COUNT_CONVENTION");
	}

	@Test
	void testGetAllDayCountConventions() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(),
				"INSERT INTO DAY_COUNT_CONVENTION(NAME) VALUES ('ACT/360')");
		Set<DayCountConvention> dccs = DayCountConventionSQL.getAllDayCountConventions();
		assertNotNull(dccs);
		assertEquals(1, dccs.size());
	}

	@Test
	void testGetDayCountConventionById() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(),
				"INSERT INTO DAY_COUNT_CONVENTION(NAME) VALUES ('ACT/365')");
		long dccId = DayCountConventionSQL.getAllDayCountConventions().iterator().next().getId();
		assertEquals("ACT/365", DayCountConventionSQL.getDayCountConventionById(dccId).getName());
	}

}