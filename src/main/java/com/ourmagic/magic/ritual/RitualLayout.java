package com.ourmagic.magic.ritual;

import java.util.ArrayList;
import java.util.List;

/** Ground-plane coordinates in blocks, relative to the selected circle center.
 * Ordered strokes are shared by the future preview, inscription path and renderer.
 * Movement between strokes is not an inscription stroke.
 */
public record RitualLayout(int radius, List<List<Point>> strokes, List<Point> offerings) {
    public record Point(double x, double z) {}
    public record Step(double x, double z, boolean mark) {}

    public RitualLayout {
        if (radius < 2 || radius > 16) throw new IllegalArgumentException("Invalid radius");
        strokes = strokes.stream().map(List::copyOf).toList();
        offerings = List.copyOf(offerings);
    }

    public static RitualLayout circular(int radius, int rings, int slots) {
        if (radius < 2 || radius > 16 || rings < 1 || rings > 3 || slots < 2 || slots > 8) {
            throw new IllegalArgumentException("Invalid layout dimensions");
        }
        List<List<Point>> strokes = new ArrayList<>();
        List<Point> offerings = new ArrayList<>();
        for (int ring = 0; ring < rings; ring++) {
            double r = radius * (1.0 - ring * 0.18);
            strokes.add(ring(0, 0, r, Math.max(24, (int) Math.ceil(2 * Math.PI * r / 0.25))));
        }
        List<Point> polygon = new ArrayList<>();
        for (int i = 0; i < slots; i++) {
            double angle = 2 * Math.PI * i / slots - Math.PI / 2;
            Point slot = new Point(radius * 0.65 * Math.cos(angle), radius * 0.65 * Math.sin(angle));
            offerings.add(slot);
            polygon.add(slot);
        }
        polygon.add(polygon.get(0));
        strokes.add(polygon);
        for (Point slot : offerings) strokes.add(ring(slot.x(), slot.z(), 0.35, 12));
        return new RitualLayout(radius, strokes, offerings);
    }

    /** Shared path indices guarantee client markings match server progress. */
    public List<Step> path() {
        List<Step> result=new ArrayList<>();
        Point last=null;
        for(List<Point> stroke:strokes) {
            for(int i=0;i<stroke.size();i++) {
                Point next=stroke.get(i);
                if(last!=null) {
                    int count=Math.max(1,(int)Math.ceil(Math.hypot(next.x()-last.x(),next.z()-last.z())/.18));
                    for(int n=1;n<=count;n++) {
                        double t=(double)n/count;
                        result.add(new Step(last.x()+(next.x()-last.x())*t,last.z()+(next.z()-last.z())*t,i!=0));
                    }
                } else result.add(new Step(next.x(),next.z(),true));
                last=next;
            }
        }
        return List.copyOf(result);
    }

    private static List<Point> ring(double x, double z, double radius, int segments) {
        List<Point> points = new ArrayList<>();
        for (int i = 0; i < segments; i++) {
            double angle = 2 * Math.PI * i / segments;
            points.add(new Point(x + radius * Math.cos(angle), z + radius * Math.sin(angle)));
        }
        points.add(points.get(0));
        return points;
    }
}
