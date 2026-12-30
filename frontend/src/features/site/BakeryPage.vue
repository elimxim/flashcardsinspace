<template>
  <div :class="['page', 'page--bg--light', 'flex-column', 'padding-auto', 'scrollbar-hidden']">
    <h2 class="bakery-question">What would you like to bake today?</h2>
    <div class="bakery-oven">
      <SmartButton
        v-for="type in Object.values(ToastType)"
        :key="type"
        :class="['bakery-button', `bakery-button--${type}`]"
        :text="type.charAt(0).toUpperCase() + type.slice(1)"
        :on-click="() => bake(type)"
        rounded
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import SmartButton from '@/shared/ui/buttons/SmartButton.vue'
import { ToastType, useSpaceToaster } from '@/shared/ui/toasts/toast-store.ts'

interface Recipe {
  title: string
  message: string
}

const toaster = useSpaceToaster()

// more recipes per type than toasts on the screen, so there is always one that isn't shown
const recipes: Record<ToastType, Recipe[]> = {
  [ToastType.SUCCESS]: [
    { title: 'The toast has landed', message: 'Butter side up. Mission Control is in tears.' },
    { title: 'Docking complete', message: 'We only scratched the other ship a little.' },
    { title: 'Black hole avoided', message: 'It was a close call, but it sucked anyway.' },
    { title: 'Aliens said yes', message: 'We forgot the question, but everyone is happy.' },
    { title: 'Orbit reached', message: 'From here on, it is all downhill. Forever.' },
    { title: 'Moon cheese found', message: 'It pairs well with this toast.' },
  ],
  [ToastType.ERROR]: [
    { title: 'Houston, we have crumbs', message: 'They are in the control panel. All of them.' },
    { title: 'Gravity not found', message: 'Please hold on to your breakfast.' },
    { title: 'Wrong planet', message: 'We told you to turn left at Saturn.' },
    { title: 'The rocket ran away', message: 'It said it needed some space.' },
    { title: 'Oxygen is loading…', message: 'Please breathe again later.' },
    { title: 'Toaster on fire', message: 'Good news: there is no air out here to burn.' },
  ],
  [ToastType.INFO]: [
    { title: 'Did you know?', message: 'In space, no one can hear you chew.' },
    { title: 'Weather on Venus', message: 'Sunny, 465 °C, with light acid showers.' },
    { title: 'Local time', message: 'Lunch. It is always lunch somewhere in orbit.' },
    { title: 'Pluto called', message: 'It still wants to talk about 2006.' },
    { title: 'Fun fact', message: 'Astronauts never drop a toast. It just leaves.' },
    { title: 'Now boarding', message: 'Flight 42 to Mars. Snacks are not included.' },
  ],
  [ToastType.WARNING]: [
    { title: 'Low on snacks', message: 'Only 3 crackers left until Jupiter.' },
    { title: 'Meteor shower ahead', message: 'Please bring a very strong umbrella.' },
    { title: 'Do not press that', message: 'Too late. Well, it was nice knowing you.' },
    { title: 'An alien is staring', message: 'Act natural and offer it a toast.' },
    { title: 'Speed limit exceeded', message: 'Light would like a word with you.' },
    { title: 'Your suit is unzipped', message: 'We did not want to say it on the radio.' },
  ],
}

function bake(type: ToastType) {
  const shown = toaster.toasts.map(({ title }) => title)
  const fresh = recipes[type].filter(({ title }) => !shown.includes(title))
  const recipe = fresh[Math.floor(Math.random() * fresh.length)]
  if (recipe) toaster.bake({ ...recipe, type, duration: 4000 })
}
</script>

<style scoped>
.bakery-question {
  margin: 0 0 1rem;
  font-weight: normal;
  text-align: center;
}

.bakery-oven {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

/* here the toasts would cover the buttons */
@media (max-width: 560px) {
  .bakery-oven {
    margin-top: auto;
  }
}

/* a toast is its color at 40% on a dark background */
.bakery-button {
  --smart-button--width: 150px;
  --smart-button--bg: color-mix(in srgb, var(--toast-color) 40%, #313131);
  --smart-button--bg--hover: color-mix(in srgb, var(--toast-color) 60%, #313131);
}

.bakery-button--success {
  --toast-color: var(--success-toast--to);
}

.bakery-button--error {
  --toast-color: var(--error-toast--to);
}

.bakery-button--info {
  --toast-color: var(--info-toast--to);
}

.bakery-button--warning {
  --toast-color: var(--warning-toast--to);
}
</style>
