import type { PropsWithChildren } from "react";
import { motion } from "framer-motion";
import { useLocation } from "react-router-dom";

export function PageTransition({ children }: PropsWithChildren) {
  const location = useLocation();

  return (
    <motion.div
      animate={{ opacity: 1, y: 0 }}
      initial={{ opacity: 0, y: 12 }}
      key={location.pathname}
      transition={{ duration: 0.25, ease: "easeOut" }}
    >
      {children}
    </motion.div>
  );
}

