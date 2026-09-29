package com.zakiaminahmad.wallbreak;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

// grid pathfinder for the enemies. two modes: a normal search that treats walls
// as solid, and a "breach" search that's allowed to walk through walls (at a
// heavy cost) so enemies can chew through a maze if the player boxes them in
// with no legal route left.
public class AStar {

    private static final int WALL_BREACH_PENALTY = 50;

    public static class Node {
        public int x, y;
        public int gCost, hCost, fCost;
        public Node parent;

        public Node(int x, int y) { this.x = x; this.y = y; }
        public void calculateFCost() { fCost = gCost + hCost; }
    }

    // what actually goes in the queue. the costs are copied in when it's pushed,
    // because changing a node's cost while it's sitting in a PriorityQueue
    // breaks the heap order and you get paths that aren't the cheapest
    private static class QueueEntry {
        final Node node;
        final int fCost, hCost;

        QueueEntry(Node node) {
            this.node = node;
            this.fCost = node.fCost;
            this.hCost = node.hCost;
        }
    }

    public static List<Node> findPath(Wall[][] map, int startX, int startY, int targetX, int targetY, boolean canBreakWalls) {
        int cols = map.length;
        int rows = map[0].length;

        // one node per cell, reused for the whole search
        Node[][] allNodes = new Node[cols][rows];
        boolean[][] closed = new boolean[cols][rows];
        boolean[][] open = new boolean[cols][rows];

        Node startNode = getOrCreate(allNodes, startX, startY);
        Node targetNode = getOrCreate(allNodes, targetX, targetY);
        startNode.gCost = 0;
        startNode.hCost = getDistance(startNode, targetNode);
        startNode.calculateFCost();

        // PriorityQueue has no decrease-key, so a node gets pushed again when it
        // finds a cheaper cost and the old entry gets skipped by the closed check
        PriorityQueue<QueueEntry> openQueue = new PriorityQueue<>(
            Comparator.<QueueEntry>comparingInt(e -> e.fCost).thenComparingInt(e -> e.hCost));
        openQueue.add(new QueueEntry(startNode));
        open[startX][startY] = true;

        int[] dx = {-1, 1, 0, 0};
        int[] dy = {0, 0, -1, 1};

        while (!openQueue.isEmpty()) {
            Node currentNode = openQueue.poll().node;
            if (closed[currentNode.x][currentNode.y]) continue;
            open[currentNode.x][currentNode.y] = false;
            closed[currentNode.x][currentNode.y] = true;

            if (currentNode.x == targetNode.x && currentNode.y == targetNode.y) {
                return retracePath(startNode, currentNode);
            }

            for (int i = 0; i < 4; i++) {
                int nx = currentNode.x + dx[i];
                int ny = currentNode.y + dy[i];
                if (nx < 0 || nx >= cols || ny < 0 || ny >= rows) continue;
                if (closed[nx][ny]) continue;

                boolean isWall = map[nx][ny] != null;
                if (!canBreakWalls && isWall) continue;

                Node neighbor = getOrCreate(allNodes, nx, ny);
                int wallPenalty = isWall ? WALL_BREACH_PENALTY : 0;
                int tentativeGCost = currentNode.gCost + getDistance(currentNode, neighbor) + wallPenalty;

                if (!open[nx][ny] || tentativeGCost < neighbor.gCost) {
                    neighbor.gCost = tentativeGCost;
                    neighbor.hCost = getDistance(neighbor, targetNode);
                    neighbor.calculateFCost();
                    neighbor.parent = currentNode;
                    openQueue.add(new QueueEntry(neighbor));
                    open[nx][ny] = true;
                }
            }
        }
        return null; // no route at all
    }

    private static Node getOrCreate(Node[][] allNodes, int x, int y) {
        if (allNodes[x][y] == null) allNodes[x][y] = new Node(x, y);
        return allNodes[x][y];
    }

    private static List<Node> retracePath(Node startNode, Node endNode) {
        List<Node> path = new ArrayList<>();
        Node currentNode = endNode;
        while (currentNode != startNode) {
            path.add(currentNode);
            currentNode = currentNode.parent;
        }
        Collections.reverse(path);
        return path;
    }

    private static int getDistance(Node nodeA, Node nodeB) {
        // manhattan distance, works since enemies only move in 4 directions
        return Math.abs(nodeA.x - nodeB.x) + Math.abs(nodeA.y - nodeB.y);
    }
}
