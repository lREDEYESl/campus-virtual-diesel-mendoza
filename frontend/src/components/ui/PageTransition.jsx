import { motion } from 'framer-motion'
import { useMotion } from '../../hooks/useReducedMotion'

export default function PageTransition({ children, className }) {
  const { duracion, reducir } = useMotion()
  return (
    <motion.div
      className={className}
      initial={{ opacity: 0, y: reducir ? 0 : 10 }}
      animate={{ opacity: 1, y: 0 }}
      exit={{ opacity: 0, y: reducir ? 0 : -6 }}
      transition={{ duration: duracion, ease: 'easeOut' }}
    >
      {children}
    </motion.div>
  )
}

export function Stagger({ children, className, retraso = 0.06 }) {
  const { reducir } = useMotion()
  return (
    <motion.div
      className={className}
      initial="oculto"
      animate="visible"
      variants={{ oculto: {}, visible: { transition: { staggerChildren: reducir ? 0 : retraso } } }}
    >
      {children}
    </motion.div>
  )
}

export function StaggerItem({ children, className }) {
  const { duracion, reducir } = useMotion()
  return (
    <motion.div
      className={className}
      variants={{ oculto: { opacity: 0, y: reducir ? 0 : 14 }, visible: { opacity: 1, y: 0, transition: { duration: duracion, ease: 'easeOut' } } }}
    >
      {children}
    </motion.div>
  )
}
