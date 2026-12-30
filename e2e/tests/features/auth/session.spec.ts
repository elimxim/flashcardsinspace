import { expectLoginPage, expectNoSets, logInAsNextUser, openAsUser } from '../../helpers/auth.ts'
import { visitorTest as test } from '../../helpers/test.ts'
import { button, input } from '../../helpers/ui.ts'

test('should show nothing of the previous user after the login has expired', async ({
  page,
  context,
  request,
}) => {
  await openAsUser(page, request)

  // the browser drops both cookies at the moment they expire
  await context.clearCookies({ name: /^(access|refresh)Token$/ })
  await input(page, 'Name').fill('Buzz')
  await button(page, 'Save').click()
  await expectLoginPage(page)

  await logInAsNextUser(page)
  await expectNoSets(page)
})
