import { describe, expect, it } from 'vitest'
import axios from 'axios'
import { configureDateTransformers } from '@/shared/api/date-transformers.ts'

async function receive(data: unknown): Promise<unknown> {
  const client = axios.create({
    adapter: async (config) => ({ data, status: 200, statusText: 'OK', headers: {}, config }),
  })
  configureDateTransformers(client)
  return (await client.get('/')).data
}

describe('configureDateTransformers', () => {
  it('should keep the null fields of a response, as the models declare them', async () => {
    const data = { id: 1, startedAt: null, nested: { reason: null }, items: [{ seqNumber: null }] }

    expect(await receive(data)).toStrictEqual(data)
  })

  it('should turn timestamps into dates and leave local dates as strings', async () => {
    const data = { createdAt: '2026-08-31T10:00:00Z', chronodate: '2026-08-31' }

    expect(await receive(data)).toStrictEqual({
      createdAt: new Date('2026-08-31T10:00:00Z'),
      chronodate: '2026-08-31',
    })
  })
})
