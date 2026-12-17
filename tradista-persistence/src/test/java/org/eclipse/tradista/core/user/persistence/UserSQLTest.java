package org.eclipse.tradista.core.user.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.util.Set;

import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.user.model.User;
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

class UserSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("LEGAL_ENTITY.sql", "USER.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@BeforeEach
	void cleanTables() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM TRADISTA_USER",
				"DELETE FROM LEGAL_ENTITY");
	}

	@Test
	void testSaveAndGetUserByIdAndLogin() {
		LegalEntity po = createPo("PO_U1");
		User user = createUser("John", "Doe", "jdoe", "secret", po);
		long userId = UserSQL.saveUser(user);
		assertTrue(userId > 0);

		User byId = UserSQL.getUserById(userId);
		assertNotNull(byId);
		assertEquals("jdoe", byId.getLogin());
		assertEquals("John", byId.getFirstName());

		User byLogin = UserSQL.getUserByLogin("jdoe");
		assertNotNull(byLogin);
		assertEquals(userId, byLogin.getId());
	}

	@Test
	void testUserLoginExists() {
		LegalEntity po = createPo("PO_U2");
		UserSQL.saveUser(createUser("Jane", "Smith", "jsmith", "pass", po));

		assertTrue(UserSQL.userLoginExists("jsmith"));
		assertFalse(UserSQL.userLoginExists("unknown"));
	}

	@Test
	void testGetAllUsersAndFilters() {
		LegalEntity po = createPo("PO_U3");
		User user = createUser("Alice", "Wonder", "awonder", "pwd", po);
		long userId = UserSQL.saveUser(user);

		Set<User> all = UserSQL.getAllUsers();
		assertNotNull(all);
		assertEquals(1, all.size());

		Set<User> bySurname = UserSQL.getUsersBySurname("Wonder");
		assertNotNull(bySurname);
		assertEquals(1, bySurname.size());

		Set<User> byPo = UserSQL.getUsersByPoId(po.getId());
		assertNotNull(byPo);
		assertEquals(1, byPo.size());

		User exact = UserSQL.getUserByFirstNameSurnameAndPoId("Alice", "Wonder", po.getId());
		assertNotNull(exact);
		assertEquals(userId, exact.getId());
	}

	@Test
	void testUpdateUser() {
		LegalEntity po = createPo("PO_U4");
		User user = createUser("Bob", "Builder", "bbuilder", "old", po);
		long userId = UserSQL.saveUser(user);

		user.setPassword("updatedSecret");
		UserSQL.saveUser(user);
		assertEquals("updatedSecret", UserSQL.getUserById(userId).getPassword());
	}

	private LegalEntity createPo(String shortName) {
		LegalEntity po = new LegalEntity(shortName);
		po.setLongName("Processing Org " + shortName);
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		po.setId(LegalEntitySQL.saveLegalEntity(po));
		return po;
	}

	private User createUser(String firstName, String surname, String login, String password, LegalEntity po) {
		User user = new User(firstName, surname, po);
		user.setLogin(login);
		user.setPassword(password);
		return user;
	}

}