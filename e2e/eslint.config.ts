import js from '@eslint/js'
import { defineConfig } from 'eslint/config'
import tseslint from 'typescript-eslint'

export default defineConfig(
  {
    linterOptions: {
      reportUnusedDisableDirectives: 'error',
    },
  },

  {
    ignores: ['build/'],
  },

  js.configs.recommended,
  ...tseslint.configs.recommended,

  {
    languageOptions: {
      parserOptions: {
        projectService: true,
        tsconfigRootDir: import.meta.dirname,
      },
    },
    rules: {
      // without await, a check that fails doesn't fail the test
      '@typescript-eslint/no-floating-promises': 'error',
      'semi': ['error', 'never'],
    },
  },
)
