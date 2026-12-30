import { openControlPanel } from '../../../helpers/control-panel.ts'
import { backSideOf, createSet } from '../../../helpers/flashcards.ts'
import { expect, test } from '../../../helpers/test.ts'
import { button, dialog, input } from '../../../helpers/ui.ts'

test('should show where the same flashcard already is', async ({ page, api }) => {
  await createSet(api, 'Planets', { WR: ['Mars'], S1: ['Venus'], S5: ['Earth'], SP: ['Pluto'] })
  await openControlPanel(page)
  await button(page, 'Add Flashcard').click()
  const modal = dialog(page, 'New Flashcard')
  const hints = {
    Mars: 'waiting for its first review',
    Venus: 'orbiting at Stage 1.',
    Earth: 'orbiting at Stage 5.',
    Pluto: 'drifting in outer space',
  }

  for (const [frontSide, hint] of Object.entries(hints)) {
    await input(modal, 'Front side').fill(frontSide)
    await input(modal, 'Back side').fill(backSideOf(frontSide))
    await expect(modal.getByText(hint)).toBeVisible()
  }

  await input(modal, 'Back side').fill('Another one')
  await expect(modal.getByText('Echo detected')).toHaveCount(0)
})
