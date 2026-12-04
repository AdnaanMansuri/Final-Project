package edu.neu.foodrescue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.neu.foodrescue.dao.EnterpriseDao;
import edu.neu.foodrescue.dao.OrganizationDao;
import edu.neu.foodrescue.model.CharityEnterprise;
import edu.neu.foodrescue.model.Enterprise;
import edu.neu.foodrescue.model.Organization;
import edu.neu.foodrescue.model.UserAccount;
import edu.neu.foodrescue.model.enums.EnterpriseType;
import edu.neu.foodrescue.model.enums.OrganizationType;
import edu.neu.foodrescue.model.enums.RoleType;
import edu.neu.foodrescue.model.role.CharityCoordinatorRole;
import edu.neu.foodrescue.service.AuthService;
import edu.neu.foodrescue.util.PasswordUtil;
import org.junit.jupiter.api.Test;

/** System Admin CRUD: enterprise -> organization -> user account, including cascade delete. */
class AdminCrudTest extends DatabaseTestBase {

    private final EnterpriseDao enterpriseDao = new EnterpriseDao();
    private final OrganizationDao organizationDao = new OrganizationDao();
    private final AuthService auth = new AuthService();

    @Test
    void seedLoginsResolveToTheirRoles() {
        for (String name : new String[]{"admin", "smanager", "staff1", "cmanager", "coord1"}) {
            assertNotNull(auth.login(name, "password123".toCharArray()), name);
        }
        assertNull(auth.login("admin", "wrong-password".toCharArray()));
        assertInstanceOf(CharityCoordinatorRole.class, auth.login("coord1", "password123".toCharArray()).getRole());
    }

    @Test
    void enterpriseOrganizationUserCrudWithCascade() {
        Enterprise e = Enterprise.of(0, "JUNIT Charity Net", EnterpriseType.CHARITY);
        enterpriseDao.create(e);
        try {
            assertInstanceOf(CharityEnterprise.class, enterpriseDao.findById(e.getId()));
            assertTrue(enterpriseDao.nameExists("junit charity net", 0), "name check is case-insensitive");
            assertTrue(e.accepts(OrganizationType.SHELTER));
            assertFalse(e.accepts(OrganizationType.BAKERY), "charity enterprise must not accept a bakery");

            e.setName("JUNIT Charity Net 2");
            enterpriseDao.update(e);
            assertEquals("JUNIT Charity Net 2", enterpriseDao.findById(e.getId()).getName());

            Organization o = new Organization(e.getId(), "JUNIT Shelter", OrganizationType.SHELTER, "1 Test St");
            organizationDao.create(o);
            o.setAddress("2 Test St");
            organizationDao.update(o);
            assertEquals("2 Test St", organizationDao.findById(o.getId()).getAddress());

            UserAccount u = new UserAccount();
            u.setUsername("junit_user");
            u.setFullName("JUnit User");
            u.setRoleType(RoleType.CHARITY_COORDINATOR);
            u.setOrganizationId(o.getId());
            u.setPasswordHash(PasswordUtil.hash("secret1"));
            userDao.create(u);
            assertNotNull(auth.login("junit_user", "secret1".toCharArray()));

            u.setPasswordHash(null); // update without changing the password
            u.setFullName("JUnit Renamed");
            userDao.update(u);
            assertNotNull(auth.login("junit_user", "secret1".toCharArray()), "password kept when left blank");
            assertEquals("JUnit Renamed", userDao.findById(u.getId()).getFullName());

            assertTrue(enterpriseDao.delete(e.getId()));
            assertNull(organizationDao.findById(o.getId()), "organization deleted with enterprise");
            assertNull(userDao.findById(u.getId()), "user deleted with organization");
        } finally {
            enterpriseDao.delete(e.getId());
        }
    }
}
