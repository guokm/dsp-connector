import fs from 'node:fs'
import path from 'node:path'
import solc from 'solc'

const rootDir = path.resolve(path.dirname(new URL(import.meta.url).pathname), '..')
const contractsDir = path.join(rootDir, 'solidity', 'contracts')
const outputDir = path.join(rootDir, 'build', 'contracts')

const contractFiles = fs.readdirSync(contractsDir).filter((name) => name.endsWith('.sol'))
if (!contractFiles.length) {
  throw new Error(`No Solidity contracts found under ${contractsDir}`)
}

const sources = Object.fromEntries(
  contractFiles.map((fileName) => [
    fileName,
    { content: fs.readFileSync(path.join(contractsDir, fileName), 'utf8') },
  ]),
)

const input = {
  language: 'Solidity',
  sources,
  settings: {
    optimizer: { enabled: false, runs: 200 },
    evmVersion: 'paris',
    outputSelection: {
      '*': {
        '*': ['abi', 'evm.bytecode.object'],
      },
    },
  },
}

const result = JSON.parse(solc.compile(JSON.stringify(input)))
const errors = Array.isArray(result.errors) ? result.errors : []
const fatalErrors = errors.filter((item) => item.severity === 'error')
if (fatalErrors.length) {
  const detail = fatalErrors.map((item) => item.formattedMessage || item.message).join('\n')
  throw new Error(`Solidity compile failed:\n${detail}`)
}

fs.mkdirSync(outputDir, { recursive: true })

for (const [sourceName, sourceContracts] of Object.entries(result.contracts || {})) {
  for (const [contractName, contractData] of Object.entries(sourceContracts || {})) {
    const abiPath = path.join(outputDir, `${contractName}.abi`)
    const binPath = path.join(outputDir, `${contractName}.bin`)
    fs.writeFileSync(abiPath, JSON.stringify(contractData.abi, null, 2))
    fs.writeFileSync(binPath, `${contractData.evm?.bytecode?.object || ''}\n`)
    console.log(`compiled ${sourceName}:${contractName}`)
  }
}

if (errors.length) {
  for (const warning of errors.filter((item) => item.severity !== 'error')) {
    console.warn(warning.formattedMessage || warning.message)
  }
}
