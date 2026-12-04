package edu.neu.foodrescue;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Runs every integration check against the Docker MySQL and prints PASS / FAIL.
 * Plain Java, no test framework. In NetBeans: right-click this file > Run File.
 * Exit code is the number of failures (0 = all passed).
 */
public final class RunAllChecks {

    private static int passed;
    private static int failed;

    private RunAllChecks() { }

    public static void main(String[] args) {
        if (!DatabaseTestBase.databaseAvailable()) {
            System.out.println("SKIPPED: MySQL is not running. Start it with: docker compose up -d");
            return;
        }

        run("Admin: seed logins resolve to their roles", AdminCrudChecks::new, AdminCrudChecks::seedLoginsResolveToTheirRoles);
        run("Admin: enterprise/organization/user CRUD + cascade", AdminCrudChecks::new,
                AdminCrudChecks::enterpriseOrganizationUserCrudWithCascade);

        run("WR1: post, approve, edit, reject, resubmit", ListingWorkflowChecks::new,
                ListingWorkflowChecks::postApproveEditRejectResubmit);
        run("WR1: expired listing cannot be approved", ListingWorkflowChecks::new,
                ListingWorkflowChecks::expiredListingCannotBeApproved);
        run("WR1: claimed items are locked", ListingWorkflowChecks::new, ListingWorkflowChecks::claimedItemsAreLocked);

        run("WR2/WR3: competing claims and pickup", ClaimWorkflowChecks::new, ClaimWorkflowChecks::competingClaimsAndPickup);
        run("WR2: claim on expired food is closed", ClaimWorkflowChecks::new, ClaimWorkflowChecks::claimOnFoodThatExpiredIsClosed);
        run("WR4: food need broadcast, respond, update, delete", ClaimWorkflowChecks::new,
                ClaimWorkflowChecks::foodNeedBroadcastRespondUpdateDelete);

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        System.exit(failed);
    }

    /** Runs one check on a fresh instance: load seed users, run, always clean up. */
    private static <T extends DatabaseTestBase> void run(String name, Supplier<T> factory, Consumer<T> check) {
        T instance = factory.get();
        if (!instance.loadSeedUsers()) {
            System.out.println("SKIP  " + name + " (seed users missing - reset with: docker compose down -v && docker compose up -d)");
            return;
        }
        try {
            check.accept(instance);
            passed++;
            System.out.println("PASS  " + name);
        } catch (Throwable t) {
            failed++;
            System.out.println("FAIL  " + name + "\n      " + t);
        } finally {
            try {
                instance.cleanUp();
            } catch (RuntimeException e) {
                System.out.println("      (cleanup problem: " + e.getMessage() + ")");
            }
        }
    }
}
