package org.eclipse.tradista.core.user.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.util.Set;

import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.user.model.User;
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

class UserSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("LEGAL_ENTITY.sql", "USER.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@Test
	void testUserCRUDAndQueries() {
		LegalEntity po = new LegalEntity("PO_USER");
		po.setLongName("Processing Org User");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		long poId = LegalEntitySQL.saveLegalEntity(po);
		po.setId(poId);

		User user = new User("John", "Doe", po);
		user.setLogin("jdoe");
		user.setPassword("secret");

		long userId = UserSQL.saveUser(user);
		assertTrue(userId > 0);
		assertTrue(UserSQL.userLoginExists("jdoe"));
		assertFalse(UserSQL.userLoginExists("unknown"));

		User byId = UserSQL.getUserById(userId);
		assertNotNull(byId);
		assertEquals("jdoe", byId.getLogin());
		assertEquals("John", byId.getFirstName());

		User byLogin = UserSQL.getUserByLogin("jdoe");
		assertNotNull(byLogin);
		assertEquals(userId, byLogin.getId());

		Set<User> all = UserSQL.getAllUsers();
		assertNotNull(all);
		assertEquals(1, all.size());

		Set<User> bySurname = UserSQL.getUsersBySurname("Doe");
		assertNotNull(bySurname);
		assertEquals(1, bySurname.size());

		Set<User> byPo = UserSQL.getUsersByPoId(poId);
		assertNotNull(byPo);
		assertEquals(1, byPo.size());

		User exact = UserSQL.getUserByFirstNameSurnameAndPoId("John", "Doe", poId);
		assertNotNull(exact);
		assertEquals(userId, exact.getId());

		user.setPassword("updatedSecret");
		UserSQL.saveUser(user);
		assertEquals("updatedSecret", UserSQL.getUserById(userId).getPassword());
	}

}