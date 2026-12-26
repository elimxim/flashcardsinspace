import { readdirSync } from 'node:fs'
import * as js from '@eslint/js'
import * as pluginVue from 'eslint-plugin-vue'
import * as tseslint from 'typescript-eslint'
import * as eslintConfigPrettier from 'eslint-config-prettier'
const prettierNs = eslintConfigPrettier as unknown as { default?: object }
const prettierConfig = (prettierNs.default ?? (eslintConfigPrettier as unknown as object))

// Which features a feature may import. A feature that isn't here may import none.
const featureImports: Record<string, string[]> = {
  'calendar': ['flashcards'],
  'control-panel': ['calendar', 'flashcards', 'review'],
  'gallery': ['flashcards', 'review'],
  'review': ['flashcards'],
}

const features = readdirSync(new URL('./src/features', import.meta.url), { withFileTypes: true })
  .filter((it) => it.isDirectory())
  .map((it) => it.name)

function forbidImports(folder: string, forbidden: string[], message: string) {
  // both '@/features/review/…' and '../review/…'
  const names = forbidden.map((it) => it.replace('features/', '')).join('|')
  const path = `^(@/|(\\.\\./)+)(features/)?(${names})(/|$)`
  return {
    files: [`src/${folder}/**/*.ts`, `src/${folder}/**/*.vue`],
    rules: {
      'no-restricted-imports': ['error', { patterns: [{ regex: path, message }] }],
      // import() isn't covered by the rule above
      'no-restricted-syntax': ['error', {
        selector: `ImportExpression[source.value=/${path.replaceAll('/', '\\u002F')}/]`,
        message,
      }],
    },
  }
}

const importBoundaries = [
  forbidImports('shared', ['features', 'router'], 'shared/ must not import features or the router'),
  ...features.map((feature) => {
    const allowed = [feature, ...(featureImports[feature] ?? [])]
    return forbidImports(
      `features/${feature}`,
      features.filter((it) => !allowed.includes(it)).map((it) => `features/${it}`),
      `${feature} may import only these features: ${featureImports[feature]?.join(', ') ?? 'none'}`,
    )
  }),
]

export default [
  {
    linterOptions: {
      reportUnusedDisableDirectives: 'error',
    },
  },

  {
    ignores: ['node_modules/', 'dist/', 'build/', 'logs/', '.gradle/', '.idea/', '**/vite.config.js'],
  },

  js.configs.recommended,
  ...tseslint.configs.recommended,
  ...pluginVue.configs['flat/recommended'],

  {
    files: ['**/*.vue'],
    languageOptions: {
      parserOptions: {
        parser: tseslint.parser,
        extraFileExtensions: ['.vue'],
      },
    },
  },

  {
    rules: {
      'vue/multi-word-component-names': 'off',
    },
  },

  {
    files: ['**/*.vue'],
    rules: {
      'vue/multi-word-component-names': 'off',
      '@typescript-eslint/no-unused-vars': ['warn', {
        "args": "after-used",
        "argsIgnorePattern": "^_",
        "varsIgnorePattern": "^_",
        "ignoreRestSiblings": true
      }],
    },
  },

  {
    files: ['**/*.ts', '**/*.tsx', '**/*.vue'],
    rules: {
      'no-undef': 'off',
      'no-unused-vars': 'off',
    },
  },

  prettierConfig,

  {
    files: ['**/*.ts', '**/*.tsx', '**/*.vue'],
    rules: {
      'semi': ['error', 'never'],
    },
  },

  ...importBoundaries,
]
