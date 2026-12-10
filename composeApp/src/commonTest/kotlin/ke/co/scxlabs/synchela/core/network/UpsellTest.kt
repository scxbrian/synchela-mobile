package ke.co.scxlabs.synchela.core.network

import kotlin.test.Test
import kotlin.test.assertEquals

class UpsellTest {
    @Test
    fun statementLimit() = assertEquals(
        "Free accounts can import 3 statements a month. Pro includes unlimited PDF statement imports.",
        withoutUpsell("Free accounts can import 3 statements a month. Upgrade to Pro for unlimited PDF statement imports."),
    )

    @Test
    fun rulesLimit() = assertEquals(
        "You've used all 10 free categorization rules. Existing rules keep working. Pro lets you add more.",
        withoutUpsell("You've used all 10 free categorization rules. Existing rules keep working—upgrade to Pro to add more."),
    )

    @Test
    fun budgetLimit() = assertEquals(
        "Free accounts can budget 3 categories. Pro includes unlimited budgets.",
        withoutUpsell("Free accounts can budget 3 categories. Upgrade to Pro for unlimited budgets."),
    )
}
