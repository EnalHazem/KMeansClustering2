package com.javferna.packtpub.mastering.kmeans.common;


    @FunctionalInterface
    public interface IterationListener {
        /**
         * Called after each K-Means iteration completes.
         *
         * @param clusters Current state of all clusters
         * @param iteration Current iteration number (1-based)
         * @param sse Current Sum of Squared Errors
         */
        void onIterationComplete(Cluster[] clusters, int iteration, double sse);
    }
