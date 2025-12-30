module com.udacity.catpoint.image {
    // Shared with other modules
    exports com.udacity.catpoint.image;
    
    // Required for image processing
    requires java.desktop; 
    requires software.amazon.awssdk.services.rekognition;
    requires software.amazon.awssdk.auth;
    requires software.amazon.awssdk.regions;

    requires software.amazon.awssdk.core;
    requires org.slf4j;
}