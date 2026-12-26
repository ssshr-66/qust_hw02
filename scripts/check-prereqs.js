const { spawnSync } = require('node:child_process')

const [nodeMajor, nodeMinor] = process.versions.node.split('.').map(Number)
const supportedNode = (nodeMajor === 20 && nodeMinor >= 19) || (nodeMajor >= 22 && (nodeMajor > 22 || nodeMinor >= 12))

if (!supportedNode) {
  console.error('需要 Node.js 20.19+ 或 22.12+')
  process.exit(1)
}

const javaResult = spawnSync('java', ['-version'], { encoding: 'utf8', shell: process.platform === 'win32' })
if (javaResult.error || javaResult.status !== 0) {
  console.error('无法运行 Java，请安装 Java 17 或更高版本并检查 PATH')
  process.exit(1)
}

const javaText = `${javaResult.stdout || ''}\n${javaResult.stderr || ''}`
const javaVersion = javaText.match(/version\s+"(?:1\.)?(\d+)/)
if (!javaVersion || Number(javaVersion[1]) < 17) {
  console.error('需要 Java 17 或更高版本')
  process.exit(1)
}

console.log(`环境检查通过：Node.js ${process.versions.node}，Java ${javaVersion[1]}+`)
